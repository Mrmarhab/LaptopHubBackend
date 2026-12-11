package com.laptophub.laptophub_backend.security.integration;

import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
class VerificationSecurityTest extends SecurityIntegrationSupport {
    @Test void emailTokenIsSingleUse() throws Exception {
        var a=register(); var s=login(a); postAuth("/email/request-verification",s.access(),null).expect(200);
        String token=captured("EmailVerificationEvent",a.email()); post("/email/verify",Map.of("token",token)).expect(200);
        var status=get(AUTH+"/email/status",s.access()); status.expect(200); assertTrue(status.data().path("emailVerified").asBoolean());
        post("/email/verify",Map.of("token",token)).expect(400);
    }
    @Test void expiredEmailTokenRejected() throws Exception {
        var a=register(); var s=login(a); postAuth("/email/request-verification",s.access(),null).expect(200);
        String token=captured("EmailVerificationEvent",a.email());
        // Keep expiration later than original creation; move creation back as well.
        jdbc.update("UPDATE laptophub.email_verification_tokens SET created_at=now()-interval '2 days', expires_at=now()-interval '1 day' WHERE user_account_id=?",a.id());
        post("/email/verify",Map.of("token",token)).expect(400);
    }
    @Test void otpIsSingleUseAndCooldownApplies() throws Exception {
        var a=register(); var s=login(a); postAuth("/phone/request-otp",s.access(),null).expect(200);
        String otp=captured("PhoneOtpEvent",a.phone()); postAuth("/phone/request-otp",s.access(),null).expect(429);
        postAuth("/phone/verify",s.access(),Map.of("otp",otp)).expect(200);
        var status=get(AUTH+"/phone/status",s.access()); status.expect(200); assertTrue(status.data().path("phoneVerified").asBoolean());
        postAuth("/phone/verify",s.access(),Map.of("otp",otp)).expect(400);
    }
    @Test void fiveWrongOtpsRevokeChallenge() throws Exception {
        var a=register(); var s=login(a); postAuth("/phone/request-otp",s.access(),null).expect(200);
        String otp=captured("PhoneOtpEvent",a.phone()), wrong=otp.equals("000000")?"111111":"000000";
        for(int i=0;i<5;i++) postAuth("/phone/verify",s.access(),Map.of("otp",wrong)).expect(400);
        postAuth("/phone/verify",s.access(),Map.of("otp",otp)).expect(400);
        assertEquals(5,jdbc.queryForObject("SELECT failed_attempts FROM laptophub.phone_verification_challenges WHERE user_account_id=?",Integer.class,a.id()));
    }
}
