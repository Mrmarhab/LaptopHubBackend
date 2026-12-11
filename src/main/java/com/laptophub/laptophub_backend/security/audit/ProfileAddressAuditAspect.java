package com.laptophub.laptophub_backend.security.audit;


import com.laptophub.laptophub_backend.security.service.CurrentUserService;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import java.util.UUID;

/** Runs outside ordinary transaction advice; captures no request arguments or PII. */
@Aspect
@Component
@Order(20)
public class ProfileAddressAuditAspect {
    private final SecurityAuditService audit;
    private final CurrentUserService current;
    public ProfileAddressAuditAspect(SecurityAuditService audit, CurrentUserService current) { this.audit=audit; this.current=current; }
    @Around("""
        execution(public * com.laptophub.laptophub_backend.user.service.UserProfileService.updateProfile(..)) ||
        execution(public * com.laptophub.laptophub_backend.address.service.AddressService.create(..)) ||
        execution(public * com.laptophub.laptophub_backend.address.service.AddressService.update(..)) ||
        execution(public * com.laptophub.laptophub_backend.address.service.AddressService.delete(..)) ||
        execution(public * com.laptophub.laptophub_backend.address.service.AddressService.setDefault(..))
        """)
    public Object record(ProceedingJoinPoint point) throws Throwable {
        UUID actor=null;
        try { actor=current.findCurrentUser().map(u->u.accountId()).orElse(null); }
        catch (RuntimeException ignored) { /* never mask the business authorization check */ }
        SecurityEventType type=switch(point.getSignature().getName()) {
            case "updateProfile" -> SecurityEventType.PROFILE_UPDATED;
            case "create" -> SecurityEventType.ADDRESS_CREATED;
            case "update" -> SecurityEventType.ADDRESS_UPDATED;
            case "delete" -> SecurityEventType.ADDRESS_DELETED;
            case "setDefault" -> SecurityEventType.ADDRESS_DEFAULT_CHANGED;
            default -> throw new IllegalStateException("Unexpected audited operation");
        };
        try {
            Object result=point.proceed();
            audit.record(type,actor,SecurityAuditReason.COMPLETED);
            return result;
        } catch (Exception e) {
            audit.record(SecurityEventType.PROFILE_ADDRESS_OPERATION_FAILED,actor,SecurityAuditReason.fromFailure(e));
            throw e;
        }
    }
    @Around("""
        execution(public * com.laptophub.laptophub_backend.user.service.AdminUserService.createDeliveryStaff(..)) ||
        execution(public * com.laptophub.laptophub_backend.user.service.AdminUserService.enable(..)) ||
        execution(public * com.laptophub.laptophub_backend.user.service.AdminUserService.disable(..)) ||
        execution(public * com.laptophub.laptophub_backend.user.service.AccountSettingsService.changePassword(..)) ||
        execution(public * com.laptophub.laptophub_backend.user.service.AccountSettingsService.requestEmail(..)) ||
        execution(public * com.laptophub.laptophub_backend.user.service.AccountSettingsService.confirmEmail(..)) ||
        execution(public * com.laptophub.laptophub_backend.user.service.AccountSettingsService.requestPhone(..)) ||
        execution(public * com.laptophub.laptophub_backend.user.service.AccountSettingsService.confirmPhone(..))
        """)
    public Object recordFailure(ProceedingJoinPoint point) throws Throwable {
        try { return point.proceed(); }
        catch (Exception ex) {
            UUID actor=null;
            try { actor=current.findCurrentUser().map(u->u.accountId()).orElse(null); }
            catch (RuntimeException ignored) { }
            audit.record(SecurityEventType.ACCOUNT_MANAGEMENT_OPERATION_FAILED,actor,SecurityAuditReason.fromFailure(ex));
            throw ex;
        }
    }
}
