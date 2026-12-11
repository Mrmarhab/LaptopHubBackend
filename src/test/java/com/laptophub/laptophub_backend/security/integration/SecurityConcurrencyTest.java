package com.laptophub.laptophub_backend.security.integration;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import static org.junit.jupiter.api.Assertions.*;
class SecurityConcurrencyTest extends SecurityIntegrationSupport {
    private List<Reply> race(Callable<Reply> action) throws Exception {
        var executor=Executors.newFixedThreadPool(2); var ready=new CountDownLatch(2); var start=new CountDownLatch(1);
        Callable<Reply> task=()->{ready.countDown(); if(!start.await(5,TimeUnit.SECONDS)) throw new IllegalStateException("Race barrier timeout"); return action.call();};
        try { var first=executor.submit(task); var second=executor.submit(task); assertTrue(ready.await(5,TimeUnit.SECONDS)); start.countDown(); return List.of(first.get(40,TimeUnit.SECONDS),second.get(40,TimeUnit.SECONDS)); }
        finally { start.countDown(); executor.shutdownNow(); }
    }
    private void expectStatuses(List<Reply> responses,int first,int second) { assertEquals(List.of(first,second).stream().sorted().toList(),responses.stream().map(Reply::status).sorted().toList()); }
    @Test void duplicateRegistrationRaceCreatesOneAccount() throws Exception {
        String email=UUID.randomUUID()+"@example.test", phone="+947"+PHONE.getAndIncrement();
        expectStatuses(race(()->post("/register",registration(email,phone))),201,409);
        assertEquals(1L,jdbc.queryForObject("SELECT count(*) FROM laptophub.user_accounts WHERE email=?",Long.class,email));
    }
    @Test void simultaneousRefreshCannotBothSucceed() throws Exception {
        var s=login(register()); var results=race(()->refresh(s.refresh())); expectStatuses(results,200,401);
        var winner=session(results.stream().filter(r->r.status()==200).findFirst().orElseThrow());
        get(AUTH+"/phone/status",winner.access()).expect(401); refresh(winner.refresh()).expect(401);
    }
    @Test void simultaneousOtpCannotBothSucceed() throws Exception {
        var a=register(); var s=login(a); postAuth("/phone/request-otp",s.access(),null).expect(200);
        String otp=captured("PhoneOtpEvent",a.phone()); expectStatuses(race(()->postAuth("/phone/verify",s.access(),Map.of("otp",otp))),200,400);
    }
    @Test void simultaneousPasswordResetCannotBothSucceed() throws Exception {
        var a=register(); verifyEmailFixture(a); post("/password/forgot",Map.of("email",a.email())).expect(200);
        String token=captured("PasswordResetEvent",a.email()); var body=Map.of("token",token,"newPassword",NEW_PASSWORD,"confirmPassword",NEW_PASSWORD);
        expectStatuses(race(()->post("/password/reset",body)),200,400);
    }
}
