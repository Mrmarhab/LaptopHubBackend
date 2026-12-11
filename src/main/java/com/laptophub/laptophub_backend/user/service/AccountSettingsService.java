package com.laptophub.laptophub_backend.user.service;

import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.repository.*;
import com.laptophub.laptophub_backend.security.service.*;
import com.laptophub.laptophub_backend.security.ratelimit.*;
import com.laptophub.laptophub_backend.security.audit.*;
import com.laptophub.laptophub_backend.security.principal.AuthenticatedUser;
import com.laptophub.laptophub_backend.exception.*;
import com.laptophub.laptophub_backend.enums.ErrorCode;
import com.laptophub.laptophub_backend.user.dto.request.*;
import com.laptophub.laptophub_backend.user.enums.AccountChangeType;
import com.laptophub.laptophub_backend.user.entity.AccountChangeChallenge;
import com.laptophub.laptophub_backend.user.repository.AccountChangeChallengeRepository;
import com.laptophub.laptophub_backend.user.event.AccountChangeDelivery;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;
@Service
public class AccountSettingsService {
 private final UserAccountRepository accounts; private final RefreshSessionRepository sessions; private final CurrentUserService current; private final PasswordService passwords; private final AccountChangeChallengeRepository challenges; private final AccountChangeSecrets secrets; private final ApplicationEventPublisher events;
 private final RateLimitService limits; private final SecurityAuditService audit;
 public AccountSettingsService(UserAccountRepository accounts,RefreshSessionRepository sessions,CurrentUserService current,PasswordService passwords,AccountChangeChallengeRepository challenges,AccountChangeSecrets secrets,ApplicationEventPublisher events,RateLimitService limits,SecurityAuditService audit){this.accounts=accounts;this.sessions=sessions;this.current=current;this.passwords=passwords;this.challenges=challenges;this.secrets=secrets;this.events=events;this.limits=limits;this.audit=audit;}
 private UserAccount lock(String password){AuthenticatedUser actor=current.getCurrentUser();
  var decision=limits.tryConsume("account:settings:"+actor.accountId(),new RateLimitPolicy(10,Duration.ofMinutes(15)));
  if(!decision.allowed())throw new RateLimitExceededException(ErrorCode.RATE_LIMIT_EXCEEDED,"Too many account settings attempts",decision.retryAfterSeconds());
  UserAccount a=accounts.findByIdForUpdate(actor.accountId()).orElseThrow(()->new UnauthorizedException(ErrorCode.INVALID_SESSION,"Invalid session"));if(!a.isEnabled()||a.getCredentialVersion()!=actor.credentialVersion()||a.getRole()!=actor.role())throw new UnauthorizedException(ErrorCode.INVALID_SESSION,"Invalid session");if(!passwords.matches(password,a.getPasswordHash()))throw new BadRequestException("INVALID_CURRENT_PASSWORD","Current password is incorrect");return a;}
 @Transactional public void changePassword(ChangePasswordRequest r){UserAccount a=lock(r.currentPassword());if(!Objects.equals(r.newPassword(),r.confirmPassword()))throw new BadRequestException("PASSWORD_MISMATCH","Passwords do not match");if(passwords.matches(r.newPassword(),a.getPasswordHash()))throw new BadRequestException("PASSWORD_UNCHANGED","Choose a different password");a.changePassword(passwords.encodePassword(r.newPassword()));finish(a,Instant.now());audit.record(SecurityEventType.PASSWORD_CHANGED,a.getId(),SecurityAuditReason.COMPLETED);}
 @Transactional public void requestEmail(EmailChangeRequest r){UserAccount a=lock(r.currentPassword());String target=r.email().strip().toLowerCase(Locale.ROOT);if(target.equals(a.getEmail())||accounts.existsByEmail(target))throw new ConflictException("EMAIL_UNAVAILABLE","Email is unavailable");issue(a,AccountChangeType.EMAIL_CHANGE,target);}
 @Transactional public void requestPhone(PhoneChangeRequest r){UserAccount a=lock(r.currentPassword());String target=r.phoneNumber();if(target.startsWith("0"))target="+94"+target.substring(1);if(!target.matches("\\+947[0-9]{8}")||target.equals(a.getPhoneNumber()))throw new BadRequestException("INVALID_PHONE_NUMBER","Choose a different valid phone number");issue(a,AccountChangeType.PHONE_CHANGE,target);}
 private void issue(UserAccount a,AccountChangeType type,String target){Instant now=Instant.now();var latest=challenges.findFirstByUserAccountIdAndChangeTypeOrderByIssuedAtDesc(a.getId(),type);if(latest.isPresent()&&now.isBefore(latest.get().getIssuedAt().plusSeconds(60)))throw new RateLimitExceededException(ErrorCode.RATE_LIMIT_EXCEEDED,"Wait before requesting another code",60);if(challenges.countByUserAccountIdAndChangeTypeAndIssuedAtAfter(a.getId(),type,now.minusSeconds(3600))>=5)throw new RateLimitExceededException(ErrorCode.RATE_LIMIT_EXCEEDED,"Too many account change requests",3600);for(var old:challenges.findByUserAccountIdAndChangeTypeAndUsedAtIsNullAndRevokedAtIsNull(a.getId(),type))old.revoke(now);challenges.flush();UUID id=UUID.randomUUID();boolean email=type==AccountChangeType.EMAIL_CHANGE;String secret=email?secrets.token():secrets.otp();challenges.save(AccountChangeChallenge.create(id,a.getId(),type,target,secrets.digest(id,secret),a.getCredentialVersion(),now,now.plus(email?Duration.ofHours(24):Duration.ofMinutes(5))));events.publishEvent(new AccountChangeDelivery.Challenge(email,target,secret));audit.record(email?SecurityEventType.EMAIL_CHANGE_REQUESTED:SecurityEventType.PHONE_CHANGE_REQUESTED,a.getId(),SecurityAuditReason.COMPLETED);}
 @Transactional(noRollbackFor=InvalidAccountChangeException.class) public void confirmEmail(ConfirmEmailChangeRequest r){UserAccount a=lock(r.currentPassword());confirm(a,AccountChangeType.EMAIL_CHANGE,r.token());}
 @Transactional(noRollbackFor=InvalidAccountChangeException.class) public void confirmPhone(ConfirmPhoneChangeRequest r){UserAccount a=lock(r.currentPassword());confirm(a,AccountChangeType.PHONE_CHANGE,r.otp());}
 private void confirm(UserAccount a,AccountChangeType type,String secret){Instant now=Instant.now();AccountChangeChallenge c=challenges.findFirstByUserAccountIdAndChangeTypeOrderByIssuedAtDesc(a.getId(),type).orElseThrow(InvalidAccountChangeException::new);if(!c.active(now,a.getCredentialVersion()))throw new InvalidAccountChangeException();if(!secrets.matches(c.getId(),secret,c.getSecretHash())){c.fail(now);throw new InvalidAccountChangeException();}if(type==AccountChangeType.EMAIL_CHANGE){if(accounts.existsByEmail(c.getTargetValue()))throw new ConflictException("EMAIL_UNAVAILABLE","Email is unavailable");a.changeVerifiedEmail(c.getTargetValue(),now);}else a.changeVerifiedPhone(c.getTargetValue(),now);c.consume(now);finish(a,now);audit.record(type==AccountChangeType.EMAIL_CHANGE?SecurityEventType.EMAIL_CHANGE_COMPLETED:SecurityEventType.PHONE_CHANGE_COMPLETED,a.getId(),SecurityAuditReason.COMPLETED);}
 private void finish(UserAccount a,Instant now){accounts.saveAndFlush(a);sessions.revokeAllSessions(a.getId(),now);}
}
