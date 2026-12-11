package com.laptophub.laptophub_backend.security.audit;

import com.laptophub.laptophub_backend.constant.ApiConstants;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class SecurityAuditContextTest {
    @AfterEach void cleanUp() {
        MDC.clear();
        RequestContextHolder.resetRequestAttributes();
        SecurityContextHolder.clearContext();
    }
    @Test void usesRemoteAddressNotForwardedHeader() {
        var request = new MockHttpServletRequest();
        request.setRemoteAddr("192.0.2.1");
        request.addHeader("X-Forwarded-For", "198.51.100.1");
        assertEquals("192.0.2.1", SecurityAuditContext.capture(request, true).ipAddress());
    }
    @Test void canDisableIpStorage() {
        var request = new MockHttpServletRequest();
        request.setRemoteAddr("192.0.2.1");
        assertNull(SecurityAuditContext.capture(request, false).ipAddress());
    }
    @Test void readsTraceAndThreadBoundRequest() {
        var trace = UUID.randomUUID().toString();
        MDC.put(ApiConstants.TRACE_ID_KEY, trace);
        var request = new MockHttpServletRequest();
        request.setRemoteAddr("2001:db8::1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        var context = SecurityAuditContext.capture(null, true);
        assertEquals(trace, context.traceId());
        assertEquals("2001:db8::1", context.ipAddress());
    }
    @Test void rejectsUntrustedMetadata() {
        var context = new SecurityAuditContext("invalid\naddress", "not-a-uuid");
        assertNull(context.ipAddress());
        assertNull(context.traceId());
    }
    @Test void obtainsAccountOnlyFromAuthenticatedJwt() {
        var id = UUID.randomUUID();
        var jwt = Jwt.withTokenValue("test").header("alg","RS256").subject(id.toString()).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
        assertEquals(id, SecurityAuditContext.authenticatedAccountId());
    }
    @Test void unknownOrInvalidPrincipalIsNotAttributed() {
        assertNull(SecurityAuditContext.authenticatedAccountId());
        var jwt = Jwt.withTokenValue("test").header("alg","RS256").subject("not-a-uuid").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
        assertNull(SecurityAuditContext.authenticatedAccountId());
    }
}
