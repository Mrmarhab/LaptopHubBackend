package com.laptophub.laptophub_backend.security.audit;


import com.laptophub.laptophub_backend.auth.enums.Role;
import com.laptophub.laptophub_backend.security.principal.AuthenticatedUser;
import com.laptophub.laptophub_backend.security.service.CurrentUserService;
import com.laptophub.laptophub_backend.exception.BadRequestException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
class ProfileAddressAuditAspectTest {
    final SecurityAuditService audit=mock(SecurityAuditService.class);
    final CurrentUserService current=mock(CurrentUserService.class);
    final ProfileAddressAuditAspect aspect=new ProfileAddressAuditAspect(audit,current);
    final UUID id=UUID.randomUUID();
    ProceedingJoinPoint point(String name) {
        when(current.findCurrentUser()).thenReturn(Optional.of(new AuthenticatedUser(id,UUID.randomUUID(),Role.CUSTOMER,0L)));
        ProceedingJoinPoint point=mock(ProceedingJoinPoint.class); Signature signature=mock(Signature.class);
        when(point.getSignature()).thenReturn(signature);when(signature.getName()).thenReturn(name);return point;
    }
    @Test void success() throws Throwable {var p=point("updateProfile");when(p.proceed()).thenReturn("result");assertEquals("result",aspect.record(p));verify(audit).record(SecurityEventType.PROFILE_UPDATED,id,SecurityAuditReason.COMPLETED);}
    @Test void addressDelete() throws Throwable {var p=point("delete");aspect.record(p);verify(audit).record(SecurityEventType.ADDRESS_DELETED,id,SecurityAuditReason.COMPLETED);}
    @Test void failureKeepsOriginalException() throws Throwable {var p=point("create");var ex=new BadRequestException("INVALID_ADDRESS","Invalid address");when(p.proceed()).thenThrow(ex);assertSame(ex,assertThrows(BadRequestException.class,()->aspect.record(p)));verify(audit).record(SecurityEventType.PROFILE_ADDRESS_OPERATION_FAILED,id,SecurityAuditReason.OPERATION_REJECTED);}
    @Test void accountFailureAuditedWithoutDuplicateSuccess() throws Throwable {
        var p=point("disable");var ex=new BadRequestException("INVALID_ADDRESS","Invalid request");
        when(p.proceed()).thenThrow(ex);assertSame(ex,assertThrows(BadRequestException.class,()->aspect.recordFailure(p)));
        verify(audit).record(SecurityEventType.ACCOUNT_MANAGEMENT_OPERATION_FAILED,id,SecurityAuditReason.OPERATION_REJECTED);
    }
    @Test void successfulAccountChangeAlreadyAuditedByService() throws Throwable {
        var p=point("disable");when(p.proceed()).thenReturn("ok");assertEquals("ok",aspect.recordFailure(p));verifyNoInteractions(audit);
    }
}
