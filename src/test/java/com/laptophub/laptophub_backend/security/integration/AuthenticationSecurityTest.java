package com.laptophub.laptophub_backend.security.integration;

import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
class AuthenticationSecurityTest extends SecurityIntegrationSupport {
    @Test void registrationStoresBcryptNotPlaintext() throws Exception {
        var a=register();
        String hash=jdbc.queryForObject("SELECT password_hash FROM laptophub.user_accounts WHERE id=?",String.class,a.id());
        assertNotNull(hash); assertNotEquals(PASSWORD,hash); assertTrue(hash.startsWith("$2"));
        assertEquals("CUSTOMER",jdbc.queryForObject("SELECT role FROM laptophub.user_accounts WHERE id=?",String.class,a.id()));
    }
    @Test void duplicateEmailRejected() throws Exception { var a=register(); post("/register",registration(a.email(),a.phone())).expect(409); }
    @Test void validLoginAndWrongPassword() throws Exception { var a=register(); loginReply(a,"WrongPassword@2026").expect(401); login(a); }
    @Test void disabledAccountCannotLogin() throws Exception { var a=register(); jdbc.update("UPDATE laptophub.user_accounts SET enabled=false WHERE id=?",a.id()); loginReply(a,PASSWORD).expect(401); }
    @Test void clientCannotChooseAdminRole() throws Exception {
        post("/register",Map.of("email",java.util.UUID.randomUUID()+"@example.test","phoneNumber","0771234567","password",PASSWORD,"confirmPassword",PASSWORD,"role","ADMIN")).expect(400);
    }
    @Test void accountLimitAppliesAcrossHttpRequests() throws Exception {
        var a=register(); for(int i=0;i<5;i++) loginReply(a,"WrongPassword@2026").expect(401);
        var denied=loginReply(a,PASSWORD); denied.expect(429); assertEquals("LOGIN_ATTEMPT_LIMIT_EXCEEDED",denied.code()); assertFalse(denied.header("Retry-After").isBlank());
    }
    @Test void successfulLoginClearsAccountCounter() throws Exception {
        var a=register(); for(int i=0;i<4;i++) loginReply(a,"WrongPassword@2026").expect(401); login(a); loginReply(a,"WrongPassword@2026").expect(401);
    }
}
