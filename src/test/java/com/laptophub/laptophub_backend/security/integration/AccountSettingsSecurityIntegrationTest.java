package com.laptophub.laptophub_backend.security.integration;

import org.junit.jupiter.api.Test;
import org.springframework.mail.SimpleMailMessage;
import org.mockito.ArgumentCaptor;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccountSettingsSecurityIntegrationTest extends SecurityIntegrationSupport {
    private static final String ME="/api/v1/users/me";
    private Reply change(String suffix,String token,Map<String,?> body) throws Exception {
        return request("POST",ME+suffix,token,body,Map.of());
    }
    private Map<String,String> passwordBody(String old,String next,String confirm){
        return Map.of("currentPassword",old,"newPassword",next,"confirmPassword",confirm);
    }
    private String emailToken(String target) {
        var captor=ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender,atLeastOnce()).send(captor.capture());
        return captor.getAllValues().stream().filter(m->Arrays.asList(m.getTo()).contains(target))
            .map(SimpleMailMessage::getText).filter(Objects::nonNull)
            .map(t->t.substring(t.lastIndexOf(' ')+1).strip()).filter(t->t.matches("[A-Za-z0-9_-]{43}"))
            .reduce((a,b)->b).orElseThrow(()->new AssertionError("Missing test email token"));
    }
    private String requestPhone(Account a,Session s,String target) throws Exception {
        change("/phone/change-request",s.access(),Map.of("currentPassword",PASSWORD,"phoneNumber",target)).expect(200);
        var captor=ArgumentCaptor.forClass(String.class);
        verify(smsProvider,atLeastOnce()).sendOtp(eq(target),captor.capture());
        String otp=captor.getValue();assertTrue(otp.matches("[0-9]{6}"));return otp;
    }
    private void assertRevoked(Session s) throws Exception {
        get(ME,s.access()).expect(401);refresh(s.refresh()).expect(401);
    }
    @Test void anonymousCannotChangePassword() throws Exception {
        change("/change-password",null,passwordBody(PASSWORD,NEW_PASSWORD,NEW_PASSWORD)).expect(401);
    }
    @Test void wrongPasswordAndMismatchDoNotRevokeSession() throws Exception {
        var a=register();var s=login(a);
        change("/change-password",s.access(),passwordBody("WrongPassword@2026",NEW_PASSWORD,NEW_PASSWORD)).expect(400);
        change("/change-password",s.access(),passwordBody(PASSWORD,NEW_PASSWORD,PASSWORD)).expect(400);
        get(ME,s.access()).expect(200);login(a);
    }
    @Test void passwordChangeRevokesAllSessions() throws Exception {
        var a=register();var s=login(a);var other=login(a);
        change("/change-password",s.access(),passwordBody(PASSWORD,NEW_PASSWORD,NEW_PASSWORD)).expect(200);
        assertRevoked(s);assertRevoked(other);loginReply(a,PASSWORD).expect(401);session(loginReply(a,NEW_PASSWORD));
    }
    @Test void emailChangeRequiresVerificationAndCannotBeReplayed() throws Exception {
        var a=register();var s=login(a);String target=UUID.randomUUID()+"@example.test";
        change("/email/change-request",s.access(),Map.of("currentPassword",PASSWORD,"email",target)).expect(200);
        assertEquals(a.email(),jdbc.queryForObject("SELECT email FROM laptophub.user_accounts WHERE id=?",String.class,a.id()));
        String secret=emailToken(target);
        String hash=jdbc.queryForObject("SELECT secret_hash FROM laptophub.account_change_challenges WHERE user_account_id=? AND change_type='EMAIL_CHANGE'",String.class,a.id());
        assertNotEquals(secret,hash);assertTrue(hash.matches("[0-9a-f]{64}"));
        change("/email/confirm-change",s.access(),Map.of("currentPassword",PASSWORD,"token",secret)).expect(200);
        assertRevoked(s);var next=login(new Account(a.id(),target,a.phone()));
        assertTrue(get(ME,next.access()).data().path("emailVerified").asBoolean());
        change("/email/confirm-change",next.access(),Map.of("currentPassword",PASSWORD,"token",secret)).expect(400);
    }
    @Test void emailAlreadyInUseRejected() throws Exception {
        var a=register();var b=register();var s=login(a);
        change("/email/change-request",s.access(),Map.of("currentPassword",PASSWORD,"email",b.email())).expect(409);
    }
    @Test void phoneChangeRevokesSessionsAndVerifiesNewNumber() throws Exception {
        var a=register();var s=login(a);String target="+947"+PHONE.getAndIncrement();
        String otp=requestPhone(a,s,target);
        assertEquals(a.phone(),jdbc.queryForObject("SELECT phone_number FROM laptophub.user_accounts WHERE id=?",String.class,a.id()));
        change("/phone/confirm-change",s.access(),Map.of("currentPassword",PASSWORD,"otp",otp)).expect(200);
        assertRevoked(s);var next=login(a);var result=get(ME,next.access());result.expect(200);
        assertEquals(target,result.data().path("phoneNumber").asText());assertTrue(result.data().path("phoneVerified").asBoolean());
    }
    @Test void cooldownAndFiveWrongOtpsPersist() throws Exception {
        var a=register();var s=login(a);String target="+947"+PHONE.getAndIncrement();String otp=requestPhone(a,s,target);
        change("/phone/change-request",s.access(),Map.of("currentPassword",PASSWORD,"phoneNumber",target)).expect(429);
        String wrong=otp.equals("000000")?"000001":"000000";
        for(int i=0;i<5;i++)change("/phone/confirm-change",s.access(),Map.of("currentPassword",PASSWORD,"otp",wrong)).expect(400);
        assertEquals(5,jdbc.queryForObject("SELECT failed_attempts FROM laptophub.account_change_challenges WHERE user_account_id=? AND change_type='PHONE_CHANGE'",Integer.class,a.id()));
        change("/phone/confirm-change",s.access(),Map.of("currentPassword",PASSWORD,"otp",otp)).expect(400);
        assertEquals(a.phone(),jdbc.queryForObject("SELECT phone_number FROM laptophub.user_accounts WHERE id=?",String.class,a.id()));
    }
    @Test void expiredPhoneChallengeRejected() throws Exception {
        var a=register();var s=login(a);String target="+947"+PHONE.getAndIncrement();String otp=requestPhone(a,s,target);
        jdbc.update("UPDATE laptophub.account_change_challenges SET issued_at=now()-interval '10 minutes', expires_at=now()-interval '5 minutes' WHERE user_account_id=?",a.id());
        change("/phone/confirm-change",s.access(),Map.of("currentPassword",PASSWORD,"otp",otp)).expect(400);
    }
    @Test void concurrentPhoneConfirmationSucceedsOnlyOnce() throws Exception {
        var a=register();var s=login(a);String target="+947"+PHONE.getAndIncrement();String otp=requestPhone(a,s,target);
        var body=Map.of("currentPassword",PASSWORD,"otp",otp);
        var pool=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);
        try {
            Callable<Integer> task=()->{start.await();return change("/phone/confirm-change",s.access(),body).status();};
            var x=pool.submit(task);var y=pool.submit(task);start.countDown();
            var statuses=List.of(x.get(40,TimeUnit.SECONDS),y.get(40,TimeUnit.SECONDS));
            assertEquals(1,statuses.stream().filter(v->v==200).count());
            assertTrue(statuses.stream().allMatch(v->v==200||v==401||v==400));
        } finally {pool.shutdownNow();}
        assertEquals(1L,jdbc.queryForObject("SELECT count(*) FROM laptophub.account_change_challenges WHERE user_account_id=? AND used_at IS NOT NULL",Long.class,a.id()));
    }
    @Test void accountSettingsRateLimitBlocksEleventhAttempt() throws Exception {
        var a=register();var s=login(a);
        for(int i=0;i<10;i++)change("/change-password",s.access(),passwordBody("WrongPassword@2026",NEW_PASSWORD,NEW_PASSWORD)).expect(400);
        change("/change-password",s.access(),passwordBody("WrongPassword@2026",NEW_PASSWORD,NEW_PASSWORD)).expect(429);
    }
}
