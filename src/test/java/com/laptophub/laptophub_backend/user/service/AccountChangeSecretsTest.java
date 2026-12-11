package com.laptophub.laptophub_backend.user.service;

import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class AccountChangeSecretsTest {
 private final AccountChangeSecrets secrets=new AccountChangeSecrets(Base64.getEncoder().encodeToString(new byte[32]));
 @Test void tokenFormat(){assertTrue(secrets.token().matches("[A-Za-z0-9_-]{43}"));}
 @Test void otpFormat(){assertTrue(secrets.otp().matches("[0-9]{6}"));}
 @Test void matching(){UUID id=UUID.randomUUID();assertTrue(secrets.matches(id,"123456",secrets.digest(id,"123456")));}
 @Test void wrongSecret(){UUID id=UUID.randomUUID();assertFalse(secrets.matches(id,"000000",secrets.digest(id,"123456")));}
 @Test void differentChallenge(){assertNotEquals(secrets.digest(UUID.randomUUID(),"123456"),secrets.digest(UUID.randomUUID(),"123456"));}
 @Test void weakKey(){assertThrows(IllegalArgumentException.class,()->new AccountChangeSecrets("AA=="));}
}
