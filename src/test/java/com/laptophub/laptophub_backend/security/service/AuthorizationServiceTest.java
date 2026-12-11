package com.laptophub.laptophub_backend.security.service;

import com.laptophub.laptophub_backend.auth.enums.Role;
import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

import com.laptophub.laptophub_backend.exception.ForbiddenException;
import com.laptophub.laptophub_backend.security.principal.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthorizationServiceTest {
    @Mock private CurrentUserService current;
    private AuthorizationService service;
    @BeforeEach void setup() { service = new AuthorizationService(current); }
    private void role(Role role) { when(current.getCurrentUser()).thenReturn(new AuthenticatedUser(UUID.randomUUID(),UUID.randomUUID(),role,0)); }
    @Test void allowsAdmin() { role(Role.ADMIN); assertDoesNotThrow(service::requireAdmin); }
    @Test void deniesCustomerAdmin() { role(Role.CUSTOMER); assertThrows(ForbiddenException.class,service::requireAdmin); }
    @Test void deniesStaffAdmin() { role(Role.DELIVERY_STAFF); assertThrows(ForbiddenException.class,service::requireAdmin); }
    @Test void allowsCustomer() { role(Role.CUSTOMER); assertDoesNotThrow(service::requireCustomer); }
    @Test void deniesAdminCustomer() { role(Role.ADMIN); assertThrows(ForbiddenException.class,service::requireCustomer); }
    @Test void allowsStaff() { role(Role.DELIVERY_STAFF); assertDoesNotThrow(service::requireDeliveryStaff); }
    @Test void deniesCustomerStaff() { role(Role.CUSTOMER); assertThrows(ForbiddenException.class,service::requireDeliveryStaff); }

    @Test void allowsAnyRole() { when(current.getRole()).thenReturn(Role.ADMIN); assertDoesNotThrow(() -> service.requireAnyRole(Role.ADMIN, Role.DELIVERY_STAFF)); }
    @Test void deniesNonmatchingRole() { when(current.getRole()).thenReturn(Role.CUSTOMER); assertThrows(ForbiddenException.class, () -> service.requireAnyRole(Role.ADMIN, Role.DELIVERY_STAFF)); }
    @Test void rejectsEmptyRoles() { assertThrows(IllegalArgumentException.class,service::requireAnyRole); verifyNoInteractions(current); }
    @Test void rejectsNullRole() { assertThrows(IllegalArgumentException.class, () -> service.requireAnyRole(Role.ADMIN,null)); verifyNoInteractions(current); }
}
