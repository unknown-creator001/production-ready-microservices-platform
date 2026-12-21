package learning.platformorders;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadLocalRandom;
import io.github.resilience4j.circuitbreaker.*;
import io.micrometer.core.instrument.*;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Resilience boundary for a READ-ONLY catalog call. Bound concurrent calls,
 * connection/request wait, retries and failure accumulation. A circuit breaker
 * is not a timeout: the two protections solve different problems.
 */
@Component
public class CatalogClient {
    public record Product(String sku,String name,long unitPriceMinor){}
    private static final class DownstreamFailure extends RuntimeException{
        DownstreamFailure(){super("Catalog unavailable.");}
    }
    private final HttpClient http=HttpClient.newBuilder().connectTimeout(Duration.ofMillis(400)).build();
    // Fail fast if all eight downstream slots are busy instead of creating endless waiters.
    private final Semaphore slots=new Semaphore(8);
    private final CircuitBreaker breaker;
    private final MeterRegistry meters;
    private final JsonMapper json;
    private final String base;

    public CatalogClient(JsonMapper json,MeterRegistry meters,@Value("${catalog.base-url}") String base){
        this.json=json;this.meters=meters;this.base=base;
        breaker=CircuitBreaker.of("catalog",CircuitBreakerConfig.custom()
                .slidingWindowSize(4).minimumNumberOfCalls(4).failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(5)).permittedNumberOfCallsInHalfOpenState(1)
                // Expected 404 is a business outcome, not a crashed dependency.
                .ignoreExceptions(ApiException.class).build());
        Gauge.builder("catalog.circuit.state",breaker,b->switch(b.getState()){
            case CLOSED->0;case OPEN->1;case HALF_OPEN->2;default->3;
        }).description("0 closed, 1 open, 2 half-open, 3 other").register(meters);
    }

    public Product get(String sku){
        if(!slots.tryAcquire()){
            metric("bulkhead_rejected");throw ApiException.unavailable("Catalog capacity is temporarily exhausted.");
        }
        try{
            Product result=breaker.executeSupplier(()->getWithRetry(sku));
            metric("success");return result;
        }catch(CallNotPermittedException e){
            metric("circuit_open");throw ApiException.unavailable("Catalog circuit is open; retry later.");
        }catch(DownstreamFailure e){
            metric("failed");throw ApiException.unavailable("Catalog temporarily unavailable.");
        }catch(ApiException notFound){
            metric("not_found");throw notFound;
        }finally{slots.release();}
    }

    /** Exactly two attempts on a failing GET, with small jitter to reduce synchronized retries. */
    private Product getWithRetry(String sku){
        for(int attempt=1;attempt<=2;attempt++){
            try{return fetch(sku);}
            catch(DownstreamFailure e){
                if(attempt==2||Thread.currentThread().isInterrupted())throw e;
                metric("retry");
                try{Thread.sleep(100L+ThreadLocalRandom.current().nextLong(50L));}
                catch(InterruptedException interrupted){Thread.currentThread().interrupt();throw new DownstreamFailure();}
            }
        }
        throw new DownstreamFailure();
    }

    private Product fetch(String sku){
        try{
            var builder=HttpRequest.newBuilder(URI.create(base+"/api/catalog/"+sku))
                    .timeout(Duration.ofMillis(700)).GET();
            String correlation=MDC.get("requestId");
            if(correlation!=null)builder.header("X-Request-ID",correlation);
            var result=http.send(builder.build(),HttpResponse.BodyHandlers.ofString());
            if(result.statusCode()==404)throw ApiException.missing("Product not found.");
            if(result.statusCode()!=200)throw new DownstreamFailure();
            Product product=json.readValue(result.body(),Product.class);
            // Validate the downstream contract; never accept a mismatching item or negative price.
            if(product==null||!sku.equals(product.sku())||product.name()==null||product.name().isBlank()
                    ||product.name().length()>120||product.unitPriceMinor()<=0||product.unitPriceMinor()>100_000_000L)
                throw new DownstreamFailure();
            return product;
        }catch(ApiException|DownstreamFailure e){throw e;}
        catch(InterruptedException e){Thread.currentThread().interrupt();throw new DownstreamFailure();}
        catch(Exception e){throw new DownstreamFailure();}
    }

    // Tags have a fixed bounded set; never tag metrics with SKU, UUID or user ID.
    private void metric(String outcome){meters.counter("catalog.client.calls","outcome",outcome).increment();}
}
