package com.laptophub.laptophub_backend.security.integration;

import org.junit.jupiter.api.Test;
import java.time.Instant;
import static org.junit.jupiter.api.Assertions.*;
class JwtSecurityTest extends SecurityIntegrationSupport {
    private static final String STATUS=AUTH+"/phone/status";
    @Test void validTokenAccepted() throws Exception { get(STATUS,login(register()).access()).expect(200); }
    @Test void tamperedSignatureRejected() throws Exception {
        String token=login(register()).access(); int index=token.lastIndexOf('.')+1;
        String altered=token.substring(0,index)+(token.charAt(index)=='A'?'B':'A')+token.substring(index+1);
        var response=get(STATUS,altered); response.expect(401); assertEquals("INVALID_ACCESS_TOKEN",response.code());
    }
    @Test void expiredSignedTokenRejected() throws Exception {
        String token=login(register()).access(); long now=Instant.now().getEpochSecond();
        get(STATUS,resign(token,p->{p.put("iat",now-1000);p.put("nbf",now-1000);p.put("exp",now-100);})).expect(401);
    }
    @Test void incorrectIssuerRejected() throws Exception { String t=login(register()).access(); get(STATUS,resign(t,p->p.put("iss","wrong-issuer"))).expect(401); }
    @Test void incorrectAudienceRejected() throws Exception { String t=login(register()).access(); get(STATUS,resign(t,p->p.putArray("aud").add("wrong-api"))).expect(401); }
    @Test void signedRoleMismatchRejected() throws Exception { String t=login(register()).access(); get(STATUS,resign(t,p->p.put("role","ADMIN"))).expect(401); }
    @Test void disabledAccountTokenRejected() throws Exception { var a=register(); var s=login(a); jdbc.update("UPDATE laptophub.user_accounts SET enabled=false WHERE id=?",a.id()); get(STATUS,s.access()).expect(401); }
    @Test void credentialVersionMismatchRejected() throws Exception { var a=register(); var s=login(a); jdbc.update("UPDATE laptophub.user_accounts SET credential_version=credential_version+1 WHERE id=?",a.id()); get(STATUS,s.access()).expect(401); }
}
