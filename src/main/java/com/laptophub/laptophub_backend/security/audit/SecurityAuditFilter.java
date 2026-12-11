package com.laptophub.laptophub_backend.security.audit;

import com.laptophub.laptophub_backend.constant.ApiConstants;
import com.laptophub.laptophub_backend.security.ratelimit.RateLimitPolicy;
import com.laptophub.laptophub_backend.security.ratelimit.RateLimitService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import static com.laptophub.laptophub_backend.security.audit.SecurityEventType.*;

/** Logs security response outcomes without changing the response. */
public class SecurityAuditFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(SecurityAuditFilter.class);
    private final SecurityAuditService auditService;
    // Separate bounded counters: audit traffic cannot evict auth limiter counters.
    private final RateLimitService auditBudget = new RateLimitService(4, Clock.systemUTC());
    private final RateLimitPolicy eventBudget;
    private final RateLimitPolicy warningBudget = new RateLimitPolicy(1, Duration.ofMinutes(1));

    public SecurityAuditFilter(SecurityAuditService auditService, int eventsPerMinute) {
        this.auditService = auditService;
        this.eventBudget = new RateLimitPolicy(eventsPerMinute, Duration.ofMinutes(1));
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return "OPTIONS".equals(request.getMethod())
                || !path.startsWith(ApiConstants.API_VERSION + "/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        chain.doFilter(request, response);

        SecurityEventType type;
        SecurityAuditReason reason;
        int status = response.getStatus();
        String challenge = response.getHeader(HttpHeaders.WWW_AUTHENTICATE);

        if (status == 429) {
            type = RATE_LIMIT_EXCEEDED;
            reason = SecurityAuditReason.RATE_LIMIT_EXCEEDED;
        } else if (status == 403) {
            type = ACCESS_DENIED;
            reason = SecurityAuditReason.ACCESS_DENIED;
        } else if ((status == 401 || status == 400)
                && challenge != null && challenge.startsWith("Bearer")) {
            type = AUTHENTICATION_FAILURE;
            if (challenge.contains("invalid_token")) {
                reason = SecurityAuditReason.INVALID_ACCESS_TOKEN;
            } else if (challenge.contains("invalid_request")) {
                reason = SecurityAuditReason.INVALID_AUTHENTICATION_REQUEST;
            } else {
                reason = SecurityAuditReason.AUTHENTICATION_REQUIRED;
            }
        } else {
            // Login/refresh service failures are recorded by the aspect, not
            // counted again as generic authentication failures here.
            return;
        }

        if (!auditBudget.tryConsume("filter-events", eventBudget).allowed()) {
            if (auditBudget.tryConsume("overflow-warning", warningBudget).allowed()) {
                log.warn("Security audit filter event budget exceeded; additional denials are not persisted in this window");
            }
            return;
        }
        auditService.recordHttp(type, SecurityAuditContext.authenticatedAccountId(), reason, request);
    }
}
