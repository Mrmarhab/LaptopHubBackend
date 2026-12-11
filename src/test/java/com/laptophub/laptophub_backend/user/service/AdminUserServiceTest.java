package com.laptophub.laptophub_backend.user.service;


import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.enums.Role;
import com.laptophub.laptophub_backend.auth.repository.*;
import com.laptophub.laptophub_backend.exception.*;
import com.laptophub.laptophub_backend.pagination.PaginationUtils;
import com.laptophub.laptophub_backend.security.principal.AuthenticatedUser;
import com.laptophub.laptophub_backend.security.service.*;
import com.laptophub.laptophub_backend.user.audit.*;
import com.laptophub.laptophub_backend.user.dto.request.CreateDeliveryStaffRequest;
import com.laptophub.laptophub_backend.user.dto.response.AdminUserResponse;
import com.laptophub.laptophub_backend.user.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.data.domain.*;
import java.time.Instant;
import java.util.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.junit.jupiter.api.Assertions.*;

class AdminUserServiceTest {
    final UserAccountRepository accounts=mock(UserAccountRepository.class);
    final UserProfileRepository profiles=mock(UserProfileRepository.class);
    final RefreshSessionRepository sessions=mock(RefreshSessionRepository.class);
    final AdminUserReadRepository reads=mock(AdminUserReadRepository.class);
    final CurrentUserService current=mock(CurrentUserService.class);
    final PasswordService passwords=mock(PasswordService.class);
    final AdminAccountAuditWriter audit=mock(AdminAccountAuditWriter.class);
    final AdminUserService service=new AdminUserService(accounts,profiles,sessions,reads,current,passwords,new PaginationUtils(20,100),audit);
    final UUID actor=UUID.randomUUID(), target=UUID.randomUUID();
    final UserAccount admin=mock(UserAccount.class);
    final UserAccount customer=mock(UserAccount.class);
    @BeforeEach void setup() {
        when(current.getCurrentUser()).thenReturn(new AuthenticatedUser(actor,UUID.randomUUID(),Role.ADMIN,0L));
        when(admin.getRole()).thenReturn(Role.ADMIN); when(admin.isEnabled()).thenReturn(true);
        when(accounts.findById(actor)).thenReturn(Optional.of(admin));
        when(accounts.findByIdForUpdate(actor)).thenReturn(Optional.of(admin));
        when(accounts.findByIdForUpdate(target)).thenReturn(Optional.of(customer));
        when(customer.getRole()).thenReturn(Role.CUSTOMER); when(customer.isEnabled()).thenReturn(true);
        when(reads.findManaged(target)).thenReturn(Optional.of(response(target)));
    }
    AdminUserResponse response(UUID id) { return new AdminUserResponse(id,"test@example.test",null,Role.CUSTOMER,true,false,false,null,null,false,Instant.now(),Instant.now(),null); }
    CreateDeliveryStaffRequest request(String confirm) {return new CreateDeliveryStaffRequest("staff@example.test","0771234567","Alex","Perera","StrongPassword@2026",confirm);}
    @Test void listUsesSafePagination() { when(reads.search(isNull(),eq(Role.CUSTOMER),eq(true),any())).thenAnswer(i->new PageImpl<>(List.of(response(target)),i.getArgument(3),1)); var result=service.list(null,Role.CUSTOMER,true,null,null,null,null); assertEquals(1,result.totalElements()); assertEquals(20,result.pageSize()); }
    @Test void deniesCustomer() {when(current.getCurrentUser()).thenReturn(new AuthenticatedUser(actor,UUID.randomUUID(),Role.CUSTOMER,0L));assertThrows(ForbiddenException.class,()->service.get(target));verifyNoInteractions(reads);}
    @Test void deniesDisabledAdmin() {when(admin.isEnabled()).thenReturn(false);assertThrows(UnauthorizedException.class,()->service.get(target));}
    @Test void deniesStaleAdmin() {when(admin.getCredentialVersion()).thenReturn(1L);assertThrows(UnauthorizedException.class,()->service.get(target));}
    @Test void rejectsAdminFilter() {assertThrows(BadRequestException.class,()->service.list(null,Role.ADMIN,null,null,null,null,null));}
    @Test void rejectsUnsafeSort() {assertThrows(BadRequestException.class,()->service.list(null,null,null,0,20,"email; DROP TABLE users",null));}
    @Test void rejectsDeepPage() {assertThrows(BadRequestException.class,()->service.list(null,null,null,10001,20,null,null));}
    @Test void rejectsOversizedSearch() {assertThrows(BadRequestException.class,()->service.list("a".repeat(101),null,null,null,null,null,null));}
    @Test void getManaged() {assertEquals(target,service.get(target).id());}
    @Test void missingManaged() {when(reads.findManaged(target)).thenReturn(Optional.empty());assertThrows(ResourceNotFoundException.class,()->service.get(target));}
    @Test void disablesAndRevokes() {service.disable(target);verify(customer).disable();verify(accounts).saveAndFlush(customer);verify(sessions).revokeAllSessions(eq(target),any(Instant.class));verify(audit).record(actor,target,AdminAccountAction.ACCOUNT_DISABLED);}
    @Test void enablesWithoutRevivingSessions() {when(customer.isEnabled()).thenReturn(false);service.enable(target);verify(customer).enable();verifyNoInteractions(sessions);verify(audit).record(actor,target,AdminAccountAction.ACCOUNT_ENABLED);}
    @Test void alreadyEnabledIsIdempotent() {service.enable(target);verify(customer,never()).enable();verifyNoInteractions(audit,sessions);}
    @Test void cannotDisableSelf() {assertThrows(ResourceNotFoundException.class,()->service.disable(actor));verifyNoInteractions(audit,sessions);}
    @Test void cannotDisableOtherAdmin() {when(customer.getRole()).thenReturn(Role.ADMIN);assertThrows(ResourceNotFoundException.class,()->service.disable(target));verifyNoInteractions(audit,sessions);}
    @Test void rejectsPasswordMismatch() {assertThrows(BadRequestException.class,()->service.createDeliveryStaff(request("wrong")));verifyNoInteractions(passwords,audit,profiles);}
    @Test void rejectsDuplicateEmail() {when(accounts.existsByEmail("staff@example.test")).thenReturn(true);assertThrows(ConflictException.class,()->service.createDeliveryStaff(request("StrongPassword@2026")));verifyNoInteractions(passwords,audit,profiles);}
}
