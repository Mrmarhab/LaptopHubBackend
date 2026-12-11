package com.laptophub.laptophub_backend.security.audit;

import com.laptophub.laptophub_backend.auth.dto.response.LoginResponse;
import com.laptophub.laptophub_backend.auth.dto.response.RegisterResponse;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.UUID;
import static com.laptophub.laptophub_backend.security.audit.SecurityEventType.*;
import static com.laptophub.laptophub_backend.security.audit.SecurityAuditReason.*;

/** Runs inside the Step 16 rate-limit advice, outside ordinary transaction advice. */
@Aspect
@Component
@Order(10)
public class SecurityAuditAspect {
    private final SecurityAuditService auditService;

    public SecurityAuditAspect(SecurityAuditService auditService) {
        this.auditService = auditService;
    }

    @Around("""
        execution(public * com.laptophub.laptophub_backend.auth.service.AuthService.register(..)) ||
        execution(public * com.laptophub.laptophub_backend.auth.service.LoginService.login(..)) ||
        execution(public * com.laptophub.laptophub_backend.auth.service.RefreshRotationService.refresh(..)) ||
        execution(public * com.laptophub.laptophub_backend.auth.service.LogoutService.logout(..)) ||
        execution(public * com.laptophub.laptophub_backend.auth.service.LogoutService.logoutAll(..)) ||
        execution(public * com.laptophub.laptophub_backend.auth.service.EmailVerificationService.requestVerification(..)) ||
        execution(public * com.laptophub.laptophub_backend.auth.service.EmailVerificationService.verify(..)) ||
        execution(public * com.laptophub.laptophub_backend.auth.service.PhoneVerificationService.requestOtp(..)) ||
        execution(public * com.laptophub.laptophub_backend.auth.service.PhoneVerificationService.verify(..)) ||
        execution(public * com.laptophub.laptophub_backend.auth.service.PasswordResetService.forgotPassword(..)) ||
        execution(public * com.laptophub.laptophub_backend.auth.service.PasswordResetService.resetPassword(..))
        """)
    public Object audit(ProceedingJoinPoint joinPoint) throws Throwable {
        String declaringType = joinPoint.getSignature().getDeclaringTypeName();
        String service = declaringType.substring(declaringType.lastIndexOf('.') + 1);
        Operation operation = operation(service + "." + joinPoint.getSignature().getName());
        if (operation == null) {
            return joinPoint.proceed();
        }

        // UUID arguments here are taken from authenticated controller context.
        // Never use arbitrary strings or raw token arguments as audit data.
        UUID accountId = null;
        if (operation.accountArgument()) {
            Object[] args = joinPoint.getArgs();
            if (args.length > 0 && args[0] instanceof UUID id) {
                accountId = id;
            }
        }

        Object result;
        try {
            result = joinPoint.proceed();
        } catch (Exception exception) {
            auditService.record(operation.failure(), accountId, fromFailure(exception));
            throw exception;
        }

        if (result instanceof LoginResponse login) {
            accountId = login.userId();
        } else if (result instanceof RegisterResponse registration) {
            accountId = registration.id();
        }

        // Refresh, email verification and password reset success are written
        // by explicit service hooks, where the verified account ID is available.
        if (operation.success() != null) {
            auditService.record(operation.success(), accountId, operation.successReason());
        }
        return result;
    }

    private Operation operation(String method) {
        return switch (method) {
            case "AuthService.register" -> op(REGISTRATION_SUCCESS, REGISTRATION_FAILURE, false, COMPLETED);
            case "LoginService.login" -> op(LOGIN_SUCCESS, LOGIN_FAILURE, false, COMPLETED);
            case "RefreshRotationService.refresh" -> op(null, REFRESH_FAILURE, false, COMPLETED);
            case "LogoutService.logout" -> op(LOGOUT, LOGOUT_FAILURE, true, COMPLETED);
            case "LogoutService.logoutAll" -> op(LOGOUT_ALL, LOGOUT_FAILURE, true, COMPLETED);
            case "EmailVerificationService.requestVerification" -> op(EMAIL_VERIFICATION_REQUESTED,
                    EMAIL_VERIFICATION_REQUEST_FAILED, true, REQUEST_PROCESSED);
            case "EmailVerificationService.verify" -> op(null, EMAIL_VERIFICATION_FAILED, false, COMPLETED);
            case "PhoneVerificationService.requestOtp" -> op(PHONE_OTP_REQUESTED,
                    PHONE_OTP_REQUEST_FAILED, true, REQUEST_PROCESSED);
            case "PhoneVerificationService.verify" -> op(PHONE_VERIFIED, PHONE_VERIFICATION_FAILED, true, COMPLETED);
            case "PasswordResetService.forgotPassword" -> op(PASSWORD_RESET_REQUESTED,
                    PASSWORD_RESET_REQUEST_FAILED, false, REQUEST_PROCESSED);
            case "PasswordResetService.resetPassword" -> op(null, PASSWORD_RESET_FAILURE, false, COMPLETED);
            default -> null;
        };
    }

    private Operation op(SecurityEventType success, SecurityEventType failure,
                         boolean accountArgument, SecurityAuditReason reason) {
        return new Operation(success, failure, accountArgument, reason);
    }

    private record Operation(SecurityEventType success, SecurityEventType failure,
                             boolean accountArgument, SecurityAuditReason successReason) {}
}
