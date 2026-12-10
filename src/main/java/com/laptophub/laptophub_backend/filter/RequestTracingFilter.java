package com.laptophub.laptophub_backend.filter;

import com.laptophub.laptophub_backend.constant.ApiConstants;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestTracingFilter extends OncePerRequestFilter {
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String traceId = UUID.randomUUID().toString();
        String previous = MDC.get(ApiConstants.TRACE_ID_KEY);
        long start = System.nanoTime();
        MDC.put(ApiConstants.TRACE_ID_KEY, traceId);
        response.setHeader(ApiConstants.TRACE_ID_HEADER, traceId);
        boolean completed = false;
        try {
            chain.doFilter(request, response);
            completed = true;
        } finally {
            try {
                log.info("Request traceId={} method={} status={} completed={} durationMs={}", traceId,
                        request.getMethod(), response.getStatus(), completed,
                        TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start));
            } finally {
                if (previous == null) MDC.remove(ApiConstants.TRACE_ID_KEY);
                else MDC.put(ApiConstants.TRACE_ID_KEY, previous);
            }
        }
    }
}
