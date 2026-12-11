package com.laptophub.laptophub_backend.security.ratelimit;

import com.laptophub.laptophub_backend.auth.dto.request.ForgotPasswordRequest;
import com.laptophub.laptophub_backend.auth.dto.request.LoginRequest;
import com.laptophub.laptophub_backend.security.audit.SecurityAuditReason;
import com.laptophub.laptophub_backend.security.audit.SecurityAuditService;
import com.laptophub.laptophub_backend.security.audit.SecurityEventType;
import com.laptophub.laptophub_backend.util.TokenUtils;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import java.time.Duration;
import java.util.Locale;

@Aspect
@Component
@Order(0)
public class AccountRateLimitAspect {
    private final LoginAttemptService loginAttemptService;
    private final RateLimitService rateLimitService;
    private final RateLimitPolicy forgotPasswordPolicy;
    private final boolean enabled;
    private final SecurityAuditService auditService;

    public AccountRateLimitAspect(
            LoginAttemptService loginAttemptService,
            RateLimitService rateLimitService,
            @Value("${app.security.rate-limit.forgot-password-account-per-hour:5}") int forgotPasswordLimit,
            @Value("${app.security.rate-limit.enabled:true}") boolean enabled,
            SecurityAuditService auditService) {
        this.loginAttemptService = loginAttemptService;
        this.rateLimitService = rateLimitService;
        this.forgotPasswordPolicy = new RateLimitPolicy(forgotPasswordLimit, Duration.ofHours(1));
        this.enabled = enabled;
        this.auditService = auditService;
    }

    @Around(value = """
            execution(public * com.laptophub.laptophub_backend.auth.service.LoginService.login(..))
            && args(request)
            """, argNames = "joinPoint,request")
    public Object protectLogin(ProceedingJoinPoint joinPoint, LoginRequest request) throws Throwable {
        if (!enabled || request == null || request.email() == null || request.email().isBlank()) {
            return joinPoint.proceed();
        }
        loginAttemptService.reserveAttempt(request.email());
        Object response = joinPoint.proceed();
        loginAttemptService.recordSuccessfulLogin(request.email());
        return response;
    }

    @Around(value = """
            execution(public * com.laptophub.laptophub_backend.auth.service.PasswordResetService.forgotPassword(..))
            && args(request)
            """, argNames = "joinPoint,request")
    public Object protectForgotPassword(ProceedingJoinPoint joinPoint, ForgotPasswordRequest request) throws Throwable {
        if (!enabled || request == null || request.email() == null || request.email().isBlank()) {
            return joinPoint.proceed();
        }
        String normalizedEmail = request.email().strip().toLowerCase(Locale.ROOT);
        String key = "forgot-password:account:" + TokenUtils.hashToken(normalizedEmail);
        RateLimitDecision decision = rateLimitService.tryConsume(key, forgotPasswordPolicy);
        if (!decision.allowed()) {
            // Generic HTTP 200 is deliberate; record the denied action internally.
            auditService.record(SecurityEventType.RATE_LIMIT_EXCEEDED, null,
                    SecurityAuditReason.ACCOUNT_RECOVERY_THROTTLED);
            return null;
        }
        return joinPoint.proceed();
    }
}
