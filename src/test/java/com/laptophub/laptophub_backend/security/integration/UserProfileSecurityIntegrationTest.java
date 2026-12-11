package com.laptophub.laptophub_backend.security.integration;

import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

/** Reuses Step 20's isolated PostgreSQL and real HTTP/JWT setup. */
class UserProfileSecurityIntegrationTest extends SecurityIntegrationSupport {
    private static final String ME = "/api/v1/users/me";
    private Reply update(String access, String first, String last) throws Exception {
        return request("PUT", ME+"/profile", access, Map.of("firstName",first,"lastName",last), Map.of());
    }
    @Test void createsThenUpdatesOneProfile() throws Exception {
        var account = register(); var session = login(account);
        var initial = get(ME, session.access()); initial.expect(200);
        assertFalse(initial.data().path("profileComplete").asBoolean());
        var created = update(session.access(), "Alex", "Perera"); created.expect(200);
        assertTrue(created.data().path("profileComplete").asBoolean());
        String profileId = created.data().path("profile").path("id").asText(); assertFalse(profileId.isBlank());
        var updated = update(session.access(), "Nimal", "Perera"); updated.expect(200);
        assertEquals(profileId, updated.data().path("profile").path("id").asText());
        assertEquals("Nimal", get(ME, session.access()).data().path("profile").path("firstName").asText());
        assertEquals(1L, jdbc.queryForObject("SELECT count(*) FROM laptophub.user_profiles WHERE user_account_id=?", Long.class, account.id()));
    }
    @Test void isolatesTwoAccounts() throws Exception {
        var a = register(); var b = register(); var sa = login(a); var sb = login(b);
        update(sa.access(), "Alex", "Perera").expect(200);
        update(sb.access(), "Nimal", "Silva").expect(200);
        assertEquals("Alex", get(ME, sa.access()).data().path("profile").path("firstName").asText());
        assertEquals("Nimal", get(ME, sb.access()).data().path("profile").path("firstName").asText());
    }
    @Test void rejectsOwnerInjection() throws Exception {
        var a = register(); var s = login(a);
        request("PUT", ME+"/profile", s.access(), Map.of("firstName","Alex","lastName","Perera","userAccountId",java.util.UUID.randomUUID().toString()), Map.of()).expect(400);
        assertEquals(0L, jdbc.queryForObject("SELECT count(*) FROM laptophub.user_profiles WHERE user_account_id=?", Long.class, a.id()));
    }
    @Test void rejectsAnonymous() throws Exception { get(ME, null).expect(401); }
}
