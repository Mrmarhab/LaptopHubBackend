package com.laptophub.laptophub_backend.security.integration;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class SessionSecurityTest extends SecurityIntegrationSupport {
    @Test void refreshRotatesAndReuseRevokesSession() throws Exception {
        var initial=login(register()); var rotated=session(refresh(initial.refresh()));
        assertNotEquals(initial.refresh(),rotated.refresh()); get(AUTH+"/phone/status",rotated.access()).expect(200);
        refresh(initial.refresh()).expect(401); refresh(rotated.refresh()).expect(401); get(AUTH+"/phone/status",rotated.access()).expect(401);
    }
    @Test void logoutRevokesOnlyCurrentSession() throws Exception {
        var a=register(); var first=login(a); var second=login(a); postAuth("/logout",first.access(),null).expect(200);
        get(AUTH+"/phone/status",first.access()).expect(401); refresh(first.refresh()).expect(401); get(AUTH+"/phone/status",second.access()).expect(200);
    }
    @Test void logoutAllRevokesEverySession() throws Exception {
        var a=register(); var first=login(a); var second=login(a); postAuth("/logout-all",first.access(),null).expect(200);
        get(AUTH+"/phone/status",first.access()).expect(401); get(AUTH+"/phone/status",second.access()).expect(401); refresh(second.refresh()).expect(401);
    }
}
