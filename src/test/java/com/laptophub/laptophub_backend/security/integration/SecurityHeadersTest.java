package com.laptophub.laptophub_backend.security.integration;

import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
class SecurityHeadersTest extends SecurityIntegrationSupport {
    @Test void securityHeadersPresent() throws Exception {
        var r=get("/api/v1/health",null); r.expect(200); assertEquals("DENY",r.header("X-Frame-Options")); assertEquals("nosniff",r.header("X-Content-Type-Options"));
    }
    @Test void unauthorizedJsonIsNotCached() throws Exception {
        var r=get(AUTH+"/phone/status",null); r.expect(401); assertEquals("no-store",r.header("Cache-Control")); assertEquals("Bearer",r.header("WWW-Authenticate")); assertTrue(r.header("Content-Type").contains("application/json"));
    }
    @Test void loginTokensAreNotCached() throws Exception { var r=loginReply(register(),PASSWORD); r.expect(200); assertTrue(r.header("Cache-Control").contains("no-store")); }
    @Test void approvedCorsPreflightSucceeds() throws Exception {
        var r=request("OPTIONS",AUTH+"/login",null,null,Map.of("Origin","http://localhost:5173","Access-Control-Request-Method","POST","Access-Control-Request-Headers","content-type"));
        assertTrue(r.status()==200||r.status()==204); assertEquals("http://localhost:5173",r.header("Access-Control-Allow-Origin"));
    }
    @Test void unapprovedCorsPreflightRejected() throws Exception {
        var r=request("OPTIONS",AUTH+"/login",null,null,Map.of("Origin","https://untrusted.example.test","Access-Control-Request-Method","POST")); r.expect(403); assertTrue(r.header("Access-Control-Allow-Origin").isBlank());
    }
}
