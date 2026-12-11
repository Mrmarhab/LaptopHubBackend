package com.laptophub.laptophub_backend.security.ratelimit;

import com.laptophub.laptophub_backend.auth.dto.request.ForgotPasswordRequest;
import com.laptophub.laptophub_backend.auth.dto.request.LoginRequest;
import com.laptophub.laptophub_backend.enums.ErrorCode;
import com.laptophub.laptophub_backend.exception.RateLimitExceededException;
import com.laptophub.laptophub_backend.exception.UnauthorizedException;
import com.laptophub.laptophub_backend.security.audit.SecurityAuditReason;
import com.laptophub.laptophub_backend.security.audit.SecurityAuditService;
import com.laptophub.laptophub_backend.security.audit.SecurityEventType;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountRateLimitAspectTest {
    @Mock private LoginAttemptService loginAttemptService;
    @Mock private RateLimitService rateLimitService;
    @Mock private ProceedingJoinPoint joinPoint;
    @Mock private SecurityAuditService auditService;
    private AccountRateLimitAspect aspect;
    private static final String EMAIL = "customer@example.com";

    @BeforeEach void setUp() {
        aspect = new AccountRateLimitAspect(loginAttemptService, rateLimitService, 5, true, auditService);
    }
    @Test void shouldReserveAttemptAndClearOnSuccess() throws Throwable {
        var request = new LoginRequest(EMAIL, "LaptopPassword@2026");
        var expected = new Object();
        when(joinPoint.proceed()).thenReturn(expected);
        assertSame(expected, aspect.protectLogin(joinPoint, request));
        var order = inOrder(loginAttemptService, joinPoint);
        order.verify(loginAttemptService).reserveAttempt(EMAIL);
        order.verify(joinPoint).proceed();
        order.verify(loginAttemptService).recordSuccessfulLogin(EMAIL);
    }
    @Test void shouldNotClearAttemptAfterFailedLogin() throws Throwable {
        when(joinPoint.proceed()).thenThrow(new UnauthorizedException("Invalid email or password"));
        assertThrows(UnauthorizedException.class, () -> aspect.protectLogin(joinPoint,
                new LoginRequest(EMAIL, "IncorrectPassword")));
        verify(loginAttemptService).reserveAttempt(EMAIL);
        verify(loginAttemptService, never()).recordSuccessfulLogin(anyString());
    }
    @Test void shouldBlockLoginBeforeAuthentication() throws Throwable {
        doThrow(new RateLimitExceededException(ErrorCode.LOGIN_ATTEMPT_LIMIT_EXCEEDED,
                "Too many login attempts", 900)).when(loginAttemptService).reserveAttempt(EMAIL);
        assertThrows(RateLimitExceededException.class, () -> aspect.protectLogin(joinPoint,
                new LoginRequest(EMAIL, "LaptopPassword@2026")));
        verifyNoInteractions(joinPoint);
    }
    @Test void shouldAllowForgotPasswordWithinLimit() throws Throwable {
        when(rateLimitService.tryConsume(anyString(), any(RateLimitPolicy.class)))
                .thenReturn(new RateLimitDecision(true,5,4,0));
        aspect.protectForgotPassword(joinPoint, new ForgotPasswordRequest(EMAIL));
        verify(joinPoint).proceed();
        verifyNoInteractions(auditService);
    }
    @Test void shouldSuppressForgotPasswordWhenLimitExceeded() throws Throwable {
        when(rateLimitService.tryConsume(anyString(), any(RateLimitPolicy.class)))
                .thenReturn(new RateLimitDecision(false,5,0,3600));
        assertNull(aspect.protectForgotPassword(joinPoint, new ForgotPasswordRequest(EMAIL)));
        verifyNoInteractions(joinPoint);
    }
    @Test void shouldAuditSuppressedRecoveryWithoutExposingEmail() throws Throwable {
        when(rateLimitService.tryConsume(anyString(), any(RateLimitPolicy.class)))
                .thenReturn(new RateLimitDecision(false,5,0,3600));
        aspect.protectForgotPassword(joinPoint, new ForgotPasswordRequest(EMAIL));
        verify(auditService).record(SecurityEventType.RATE_LIMIT_EXCEEDED, null,
                SecurityAuditReason.ACCOUNT_RECOVERY_THROTTLED);
    }
    @Test void shouldBypassWhenDisabled() throws Throwable {
        var disabled = new AccountRateLimitAspect(loginAttemptService, rateLimitService, 5, false, auditService);
        disabled.protectLogin(joinPoint, new LoginRequest(EMAIL,"LaptopPassword@2026"));
        verify(joinPoint).proceed();
        verifyNoInteractions(loginAttemptService, rateLimitService, auditService);
    }
}
