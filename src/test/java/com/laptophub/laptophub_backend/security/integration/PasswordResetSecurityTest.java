package com.laptophub.laptophub_backend.security.integration;

import org.junit.jupiter.api.Test;
import java.util.Map;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
class PasswordResetSecurityTest extends SecurityIntegrationSupport {
    private Map<String,String> resetBody(String token) { return Map.of("token",token,"newPassword",NEW_PASSWORD,"confirmPassword",NEW_PASSWORD); }
    @Test void resetRevokesSessionsAndChangesPassword() throws Exception {
        var a=register(); verifyEmailFixture(a); var s=login(a);
        post("/password/forgot",Map.of("email",a.email())).expect(200); String token=captured("PasswordResetEvent",a.email());
        post("/password/reset",resetBody(token)).expect(200);
        get(AUTH+"/phone/status",s.access()).expect(401); refresh(s.refresh()).expect(401);
        loginReply(a,PASSWORD).expect(401); loginReply(a,NEW_PASSWORD).expect(200);
        post("/password/reset",resetBody(token)).expect(400);
    }
    @Test void forgotPasswordDoesNotRevealAccountExistence() throws Exception {
        var a=register(); verifyEmailFixture(a);
        var known=post("/password/forgot",Map.of("email",a.email())); var unknown=post("/password/forgot",Map.of("email",UUID.randomUUID()+"@example.test"));
        known.expect(200); unknown.expect(200); assertEquals(known.json().path("message").asText(),unknown.json().path("message").asText());
    }
    @Test void expiredResetTokenRejected() throws Exception {
        var a=register(); verifyEmailFixture(a); post("/password/forgot",Map.of("email",a.email())).expect(200);
        String token=captured("PasswordResetEvent",a.email());
        jdbc.update("UPDATE laptophub.password_reset_tokens SET issued_at=now()-interval '2 hours',expires_at=now()-interval '1 hour' WHERE user_account_id=?",a.id());
        post("/password/reset",resetBody(token)).expect(400); login(a);
    }
}
