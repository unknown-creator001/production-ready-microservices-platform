package learning.platformorders;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import com.sun.net.httpserver.HttpServer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.*;
import tools.jackson.databind.json.JsonMapper;
import static org.assertj.core.api.Assertions.*;

/** A local HTTP stub checks retries and circuit behavior without a Spring context. */
class CatalogClientTest {
    HttpServer stub;
    AtomicInteger calls=new AtomicInteger();
    AtomicInteger status=new AtomicInteger(200);
    CatalogClient client;
    SimpleMeterRegistry meters;

    @BeforeEach void start()throws Exception{
        stub=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        stub.createContext("/api/catalog/",exchange->{
            calls.incrementAndGet();
            byte[] body="{\"sku\":\"NOTE-01\",\"name\":\"Notebook\",\"unitPriceMinor\":1250}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type","application/json");
            exchange.sendResponseHeaders(status.get(),body.length);
            try(var out=exchange.getResponseBody()){out.write(body);}
        });
        stub.start();
        meters=new SimpleMeterRegistry();
        client=new CatalogClient(JsonMapper.builder().build(),meters,"http://127.0.0.1:"+stub.getAddress().getPort());
    }
    @AfterEach void stop(){stub.stop(0);meters.close();}

    @Test void successReadsTrustedPrice(){
        assertThat(client.get("NOTE-01").unitPriceMinor()).isEqualTo(1250);
        assertThat(calls.get()).isEqualTo(1);
    }
    @Test void notFoundDoesNotRetry(){
        status.set(404);
        assertThatThrownBy(()->client.get("NOTE-01")).isInstanceOf(ApiException.class).hasMessage("Product not found.");
        assertThat(calls.get()).isEqualTo(1);
    }
    @Test void boundedRetriesAndOpenCircuit(){
        status.set(503);
        for(int i=0;i<4;i++)assertThatThrownBy(()->client.get("NOTE-01")).isInstanceOf(ApiException.class);
        assertThat(calls.get()).isEqualTo(8);
        assertThatThrownBy(()->client.get("NOTE-01")).hasMessageContaining("circuit is open");
        assertThat(calls.get()).isEqualTo(8); // short circuit makes no network call
        assertThat(meters.counter("catalog.client.calls","outcome","circuit_open").count()).isEqualTo(1.0);
    }
}
