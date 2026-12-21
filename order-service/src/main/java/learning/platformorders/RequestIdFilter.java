package learning.platformorders;

import java.io.IOException;
import java.util.UUID;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * A bounded request identifier ties log entries across HTTP hops. Validate
 * incoming IDs to prevent injecting newlines or arbitrary unbounded context.
 * This is correlation, not distributed tracing with spans.
 */
@Component
public class RequestIdFilter extends OncePerRequestFilter {
    private static final Logger log=LoggerFactory.getLogger(RequestIdFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)
            throws ServletException,IOException{
        String id=request.getHeader("X-Request-ID");
        if(id==null||!id.matches("[A-Za-z0-9_-]{1,64}"))id=UUID.randomUUID().toString();
        response.setHeader("X-Request-ID",id);
        MDC.put("requestId",id);
        long start=System.nanoTime();
        try{
            chain.doFilter(request,response);
        }finally{
            // Log method/status/latency only; do not log request bodies or credentials.
            log.info("method={} status={} elapsedMs={}",request.getMethod(),response.getStatus(),
                    (System.nanoTime()-start)/1_000_000);
            MDC.remove("requestId"); // Thread pool threads are reused for unrelated requests.
        }
    }
}
