package com.laptophub.laptophub_backend.security.integration;

import com.laptophub.laptophub_backend.security.service.OwnershipService;
import com.laptophub.laptophub_backend.exception.ForbiddenException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class AuthorizationSecurityTest extends SecurityIntegrationSupport {
    @Autowired OwnershipService ownership;
    @Autowired JwtDecoder decoder;
    @Test void protectedEndpointRequiresAuthentication() throws Exception { var r=get(AUTH+"/phone/status",null); r.expect(401); assertEquals("AUTHENTICATION_REQUIRED",r.code()); }
    @Test void customerCannotAccessUnapprovedAdminEndpoint() throws Exception { var r=get("/api/v1/admin/products",login(register()).access()); r.expect(403); assertEquals("ACCESS_DENIED",r.code()); }
    @Test void evenAdminCannotAccessUnapprovedEndpoint() throws Exception { var a=register(); jdbc.update("UPDATE laptophub.user_accounts SET role='ADMIN' WHERE id=?",a.id()); get("/api/v1/unknown",login(a).access()).expect(403); }
    @Test void realJwtOwnershipCheckRejectsOtherAccount() throws Exception {
        var a=register(); var b=register(); var s=login(a);
        var context=SecurityContextHolder.createEmptyContext(); context.setAuthentication(new JwtAuthenticationToken(decoder.decode(s.access()),List.of()));
        SecurityContextHolder.setContext(context);
        try { assertDoesNotThrow(()->ownership.requireOwnership(a.id())); assertThrows(ForbiddenException.class,()->ownership.requireOwnership(b.id())); }
        finally { SecurityContextHolder.clearContext(); }
    }
}
