package com.laptophub.laptophub_backend.user.event;

import com.laptophub.laptophub_backend.auth.provider.SmsProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionPhase;
import org.slf4j.LoggerFactory;
@Component
public class AccountChangeDelivery {
 public record Challenge(boolean email,String target,String secret) { @Override public String toString(){return "Challenge[REDACTED]";} }
 private final JavaMailSender mail; private final SmsProvider sms; private final String from;
 public AccountChangeDelivery(JavaMailSender mail,SmsProvider sms,@Value("${app.mail.from}") String from){this.mail=mail;this.sms=sms;this.from=from;}
 @TransactionalEventListener(phase=TransactionPhase.AFTER_COMMIT)
 public void deliver(Challenge event){try{if(event.email()){SimpleMailMessage m=new SimpleMailMessage();m.setFrom(from);m.setTo(event.target());m.setSubject("LaptopHub email change verification");m.setText("Enter this token in your authenticated account settings: "+event.secret());mail.send(m);}else sms.sendOtp(event.target(),event.secret());}catch(RuntimeException e){LoggerFactory.getLogger(getClass()).warn("Account change delivery failed: {}",e.getClass().getSimpleName());}}
}
