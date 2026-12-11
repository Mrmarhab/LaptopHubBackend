package com.laptophub.laptophub_backend.security.audit;

import com.laptophub.laptophub_backend.auth.dto.response.LoginResponse;
import com.laptophub.laptophub_backend.auth.dto.response.RegisterResponse;
import com.laptophub.laptophub_backend.auth.enums.Role;
import com.laptophub.laptophub_backend.enums.ErrorCode;
import com.laptophub.laptophub_backend.exception.UnauthorizedException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static com.laptophub.laptophub_backend.security.audit.SecurityEventType.*;
import static com.laptophub.laptophub_backend.security.audit.SecurityAuditReason.*;

class SecurityAuditAspectTest {
    private SecurityAuditService service;
    private SecurityAuditAspect aspect;
    private final UUID id = UUID.randomUUID();

    @BeforeEach void setUp() {
        service = mock(SecurityAuditService.class);
        aspect = new SecurityAuditAspect(service);
    }
    private ProceedingJoinPoint point(String type, String method, Object... args) {
        var point = mock(ProceedingJoinPoint.class);
        var signature = mock(Signature.class);
        when(point.getSignature()).thenReturn(signature);
        when(signature.getDeclaringTypeName()).thenReturn("com.laptophub.laptophub_backend.auth.service." + type);
        when(signature.getName()).thenReturn(method);
        when(point.getArgs()).thenReturn(args);
        return point;
    }
    @Test void recordsLoginSuccessWithResponseAccountId() throws Throwable {
        var point = point("LoginService", "login");
        var result = new LoginResponse("fake-access", "fake-refresh", "Bearer", 900L,
                Instant.now().plusSeconds(3600), id, "test@example.com", Role.CUSTOMER, true, false);
        when(point.proceed()).thenReturn(result);
        assertSame(result, aspect.audit(point));
        verify(service).record(LOGIN_SUCCESS, id, COMPLETED);
    }
    @Test void recordsFailedLoginWithoutUnverifiedAccountAttribution() throws Throwable {
        var point = point("LoginService", "login", "untrusted-email");
        var error = new UnauthorizedException(ErrorCode.INVALID_CREDENTIALS, "secret diagnostic message");
        when(point.proceed()).thenThrow(error);
        assertSame(error, assertThrows(UnauthorizedException.class, () -> aspect.audit(point)));
        verify(service).record(LOGIN_FAILURE, null, INVALID_CREDENTIALS);
    }
    @Test void recordsRegistrationId() throws Throwable {
        var point = point("AuthService", "register");
        var result = new RegisterResponse(id,"test@example.com","+94771234567",Role.CUSTOMER,false,false,Instant.now());
        when(point.proceed()).thenReturn(result);
        aspect.audit(point);
        verify(service).record(REGISTRATION_SUCCESS, id, COMPLETED);
    }
    @Test void recordsLogoutAccount() throws Throwable {
        aspect.audit(point("LogoutService", "logout", id, UUID.randomUUID()));
        verify(service).record(LOGOUT, id, COMPLETED);
    }
    @Test void recordsLogoutAllAccount() throws Throwable {
        aspect.audit(point("LogoutService", "logoutAll", id, UUID.randomUUID(), 0L));
        verify(service).record(LOGOUT_ALL, id, COMPLETED);
    }
    @Test void recordsRequestNotEmailDelivery() throws Throwable {
        aspect.audit(point("PasswordResetService", "forgotPassword"));
        verify(service).record(PASSWORD_RESET_REQUESTED, null, REQUEST_PROCESSED);
    }
    @Test void recordsPhoneVerificationAccount() throws Throwable {
        aspect.audit(point("PhoneVerificationService", "verify", id));
        verify(service).record(PHONE_VERIFIED, id, COMPLETED);
    }
    @Test void doesNotDuplicateExplicitPublicTokenSuccessEvents() throws Throwable {
        aspect.audit(point("RefreshRotationService", "refresh"));
        aspect.audit(point("EmailVerificationService", "verify"));
        aspect.audit(point("PasswordResetService", "resetPassword"));
        verifyNoInteractions(service);
    }
    @Test void recordsRefreshFailureAndPreservesException() throws Throwable {
        var point = point("RefreshRotationService", "refresh");
        var exception = new UnauthorizedException(ErrorCode.INVALID_REFRESH_TOKEN,"Invalid token");
        when(point.proceed()).thenThrow(exception);
        assertSame(exception, assertThrows(UnauthorizedException.class, () -> aspect.audit(point)));
        verify(service).record(REFRESH_FAILURE, null, INVALID_REFRESH_TOKEN);
    }
    @Test void unexpectedExceptionsNeverExposeRawMessage() throws Throwable {
        var point = point("PasswordResetService", "resetPassword");
        when(point.proceed()).thenThrow(new IllegalStateException("raw token must not be logged"));
        assertThrows(IllegalStateException.class, () -> aspect.audit(point));
        verify(service).record(PASSWORD_RESET_FAILURE, null, UNEXPECTED_ERROR);
    }
}
