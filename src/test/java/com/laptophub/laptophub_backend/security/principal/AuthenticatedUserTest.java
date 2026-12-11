package com.laptophub.laptophub_backend.security.principal;

import com.laptophub.laptophub_backend.auth.enums.Role;
import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class AuthenticatedUserTest {
    private final UUID account = UUID.randomUUID(), session = UUID.randomUUID();
    @Test void createsUser() {
        var user = new AuthenticatedUser(account, session, Role.CUSTOMER, 0L);
        assertEquals(account, user.accountId());
        assertEquals(session, user.sessionId());
        assertEquals(Role.CUSTOMER, user.role());
        assertEquals(0L, user.credentialVersion());
    }
    @Test void identifiesAdmin() {
        var user = new AuthenticatedUser(account, session, Role.ADMIN, 0L);
        assertEquals(true, user.isAdmin());
        assertEquals(false, user.isCustomer());
        assertEquals(false, user.isDeliveryStaff());
    }
    @Test void identifiesCustomer() {
        var user = new AuthenticatedUser(account, session, Role.CUSTOMER, 0L);
        assertEquals(false, user.isAdmin());
        assertEquals(true, user.isCustomer());
        assertEquals(false, user.isDeliveryStaff());
    }
    @Test void identifiesDeliveryStaff() {
        var user = new AuthenticatedUser(account, session, Role.DELIVERY_STAFF, 0L);
        assertEquals(false, user.isAdmin());
        assertEquals(false, user.isCustomer());
        assertEquals(true, user.isDeliveryStaff());
    }

    @Test void rejectsNegativeVersion() { assertThrows(IllegalArgumentException.class, () -> new AuthenticatedUser(account, session, Role.CUSTOMER, -1)); }
    @Test void rejectsNullAccount() { assertThrows(NullPointerException.class, () -> new AuthenticatedUser(null, session, Role.CUSTOMER, 0)); }
    @Test void rejectsNullSession() { assertThrows(NullPointerException.class, () -> new AuthenticatedUser(account, null, Role.CUSTOMER, 0)); }
    @Test void rejectsNullRole() { assertThrows(NullPointerException.class, () -> new AuthenticatedUser(account, session, null, 0)); }
}
