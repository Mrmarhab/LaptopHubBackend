package com.laptophub.laptophub_backend.user.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.security.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
@Component
public class AccountChangeSecrets {
 private final byte[] key; private final SecureRandom random=new SecureRandom();
 public AccountChangeSecrets(@Value("${app.security.otp-hmac-key}") String encoded){key=Base64.getDecoder().decode(encoded); if(key.length<32) throw new IllegalArgumentException("OTP key must be at least 32 bytes");}
 public String token(){byte[] bytes=new byte[32];random.nextBytes(bytes);return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);}
 public String otp(){return String.format(Locale.ROOT,"%06d",random.nextInt(1000000));}
 public String digest(UUID id,String secret){try{Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(key,"HmacSHA256"));return HexFormat.of().formatHex(mac.doFinal(("account-change:"+id+":"+secret).getBytes(StandardCharsets.UTF_8)));}catch(GeneralSecurityException e){throw new IllegalStateException(e);}}
 public boolean matches(UUID id,String secret,String expected){return secret!=null && MessageDigest.isEqual(digest(id,secret).getBytes(StandardCharsets.US_ASCII),expected.getBytes(StandardCharsets.US_ASCII));}
}
