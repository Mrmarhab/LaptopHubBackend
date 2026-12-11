package com.laptophub.laptophub_backend.user.entity;

import com.laptophub.laptophub_backend.entity.BaseEntity;
import com.laptophub.laptophub_backend.user.enums.AccountChangeType;
import jakarta.persistence.*;
import lombok.Getter;
import java.time.Instant;
import java.util.UUID;
@Getter @Entity @Table(name="account_change_challenges",schema="laptophub")
public class AccountChangeChallenge extends BaseEntity {
 @Id private UUID id;
 @Column(name="user_account_id",nullable=false,updatable=false) private UUID userAccountId;
 @Enumerated(EnumType.STRING) @Column(name="change_type",nullable=false,length=30,updatable=false) private AccountChangeType changeType;
 @Column(name="target_value",nullable=false,length=254,updatable=false) private String targetValue;
 @Column(name="secret_hash",nullable=false,length=64,updatable=false) private String secretHash;
 @Column(name="credential_version",nullable=false,updatable=false) private long credentialVersion;
 @Column(name="failed_attempts",nullable=false) private int failedAttempts;
 @Column(name="issued_at",nullable=false,updatable=false) private Instant issuedAt;
 @Column(name="expires_at",nullable=false,updatable=false) private Instant expiresAt;
 @Column(name="used_at") private Instant usedAt;
 @Column(name="revoked_at") private Instant revokedAt;
 protected AccountChangeChallenge() {}
 public static AccountChangeChallenge create(UUID id, UUID account, AccountChangeType type, String target, String hash, long version, Instant now, Instant expiry) {
  AccountChangeChallenge c=new AccountChangeChallenge(); c.id=id; c.userAccountId=account; c.changeType=type; c.targetValue=target; c.secretHash=hash; c.credentialVersion=version; c.issuedAt=now; c.expiresAt=expiry; return c;
 }
 public boolean active(Instant now,long version) { return usedAt==null && revokedAt==null && failedAttempts<5 && now.isBefore(expiresAt) && version==credentialVersion; }
 public void fail(Instant now) { if(++failedAttempts>=5) revoke(now); }
 public void revoke(Instant now) { if(usedAt==null && revokedAt==null) revokedAt=now; }
 public void consume(Instant now) { usedAt=now; }
}
