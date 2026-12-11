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
class OwnershipServiceTest {
    @Mock private CurrentUserService current;
    private OwnershipService service;
    private final UUID own = UUID.randomUUID(), other = UUID.randomUUID();
    @BeforeEach void setup() { service = new OwnershipService(current); }
    private void role(Role role) { when(current.getCurrentUser()).thenReturn(new AuthenticatedUser(own,UUID.randomUUID(),role,0)); }
    @Test void identifiesOwner() { when(current.getAccountId()).thenReturn(own); assertTrue(service.isOwner(own)); }
    @Test void rejectsOtherOwner() { when(current.getAccountId()).thenReturn(own); assertFalse(service.isOwner(other)); }
    @Test void rejectsNullOwner() { when(current.getAccountId()).thenReturn(own); assertFalse(service.isOwner(null)); }
    @Test void allowsOwnResource() { when(current.getAccountId()).thenReturn(own); assertDoesNotThrow(() -> service.requireOwnership(own)); }
    @Test void deniesOtherResource() { when(current.getAccountId()).thenReturn(own); assertThrows(ForbiddenException.class, () -> service.requireOwnership(other)); }
    @Test void allowsCustomerOwner() { role(Role.CUSTOMER); assertDoesNotThrow(() -> service.requireOwnerOrAdmin(own)); }
    @Test void allowsAdminOther() { role(Role.ADMIN); assertDoesNotThrow(() -> service.requireOwnerOrAdmin(other)); }
    @Test void deniesCustomerOther() { role(Role.CUSTOMER); assertThrows(ForbiddenException.class, () -> service.requireOwnerOrAdmin(other)); }
    @Test void deniesMissingOwner() { role(Role.ADMIN); assertThrows(ForbiddenException.class, () -> service.requireOwnerOrAdmin(null)); }
    @Test void allowsAssignedStaff() { role(Role.DELIVERY_STAFF); assertDoesNotThrow(() -> service.requireAssignedDeliveryStaffOrAdmin(own)); }
    @Test void deniesUnassignedStaff() { role(Role.DELIVERY_STAFF); assertThrows(ForbiddenException.class, () -> service.requireAssignedDeliveryStaffOrAdmin(other)); }
    @Test void deniesNullAssignment() { role(Role.DELIVERY_STAFF); assertThrows(ForbiddenException.class, () -> service.requireAssignedDeliveryStaffOrAdmin(null)); }
    @Test void allowsAdminDelivery() { role(Role.ADMIN); assertDoesNotThrow(() -> service.requireAssignedDeliveryStaffOrAdmin(other)); }
    @Test void allowsAdminUnassigned() { role(Role.ADMIN); assertDoesNotThrow(() -> service.requireAssignedDeliveryStaffOrAdmin(null)); }
    @Test void deniesCustomerDelivery() { role(Role.CUSTOMER); assertThrows(ForbiddenException.class, () -> service.requireAssignedDeliveryStaffOrAdmin(own)); }
}
