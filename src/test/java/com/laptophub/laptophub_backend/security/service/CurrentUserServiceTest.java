package com.laptophub.laptophub_backend.security.service;

import com.laptophub.laptophub_backend.auth.enums.Role;
import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

import com.laptophub.laptophub_backend.exception.UnauthorizedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import java.time.Instant;
import java.util.List;

class CurrentUserServiceTest {
    private final CurrentUserService service = new CurrentUserService();
    private final UUID account = UUID.randomUUID(), session = UUID.randomUUID();
    @BeforeEach void setup() { SecurityContextHolder.clearContext(); }
    @AfterEach void cleanup() { SecurityContextHolder.clearContext(); }
    private Jwt.Builder builder() {
        return Jwt.withTokenValue("test-token").header("alg", "RS256")
            .subject(account.toString()).claim("sid", session.toString())
            .claim("role", "CUSTOMER").claim("credential_version", 0L)
            .claim("token_type", "access").issuedAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(900));
    }
    private void authenticate(Jwt.Builder b) {
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(b.build(), List.of()));
    }
    @Test void returnsUser() { authenticate(builder()); var u = service.getCurrentUser(); assertEquals(account,u.accountId()); assertEquals(session,u.sessionId()); assertEquals(Role.CUSTOMER,u.role()); assertEquals(0L,u.credentialVersion()); }
    @Test void returnsAccount() { authenticate(builder()); assertEquals(account,service.getAccountId()); }
    @Test void returnsSession() { authenticate(builder()); assertEquals(session,service.getSessionId()); }
    @Test void returnsVersion() { authenticate(builder().claim("credential_version",3L)); assertEquals(3L,service.getCredentialVersion()); }
    @Test void identifiesCustomer() { authenticate(builder()); assertTrue(service.isCustomer()); assertFalse(service.isAdmin()); }
    @Test void identifiesAdmin() { authenticate(builder().claim("role","ADMIN")); assertTrue(service.isAdmin()); assertEquals(Role.ADMIN,service.getRole()); }
    @Test void identifiesDeliveryStaff() { authenticate(builder().claim("role","DELIVERY_STAFF")); assertTrue(service.isDeliveryStaff()); }
    @Test void rejectsMissingAuthentication() { assertThrows(UnauthorizedException.class, service::getCurrentUser); }
    @Test void guestIsEmpty() { assertTrue(service.findCurrentUser().isEmpty()); assertFalse(service.isAuthenticated()); }
    @Test void rejectsNonJwt() { SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated("test","test",List.of())); assertThrows(UnauthorizedException.class,service::getCurrentUser); }
    @Test void rejectsInvalidAccount() { authenticate(builder().subject("invalid")); assertThrows(UnauthorizedException.class, service::getCurrentUser); }
    @Test void rejectsInvalidSession() { authenticate(builder().claim("sid","invalid")); assertThrows(UnauthorizedException.class, service::getCurrentUser); }
    @Test void rejectsUnknownRole() { authenticate(builder().claim("role","UNKNOWN")); assertThrows(UnauthorizedException.class, service::getCurrentUser); }
    @Test void rejectsRefresh() { authenticate(builder().claim("token_type","refresh")); assertThrows(UnauthorizedException.class, service::getCurrentUser); }
    @Test void rejectsNegativeVersion() { authenticate(builder().claim("credential_version",-1L)); assertThrows(UnauthorizedException.class, service::getCurrentUser); }
    @Test void rejectsInvalidVersion() { authenticate(builder().claim("credential_version","invalid")); assertThrows(UnauthorizedException.class, service::getCurrentUser); }
    @Test void rejectsMissingSession() { authenticate(builder().claims(c -> c.remove("sid"))); assertThrows(UnauthorizedException.class, service::getCurrentUser); }
}
