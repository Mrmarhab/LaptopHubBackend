package com.laptophub.laptophub_backend.auth.entity;

import com.laptophub.laptophub_backend.entity.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.Getter;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Getter
@Entity
@Table(
        name = "phone_verification_challenges",
        schema = "laptophub"
)
public class PhoneVerificationChallenge extends BaseEntity {

    @Id
    private UUID id;

    @Column(
            name = "user_account_id",
            nullable = false,
            updatable = false
    )
    private UUID userAccountId;

    @Column(
            name = "phone_number",
            nullable = false,
            updatable = false,
            length = 12
    )
    private String phoneNumber;

    @Column(
            name = "otp_hash",
            nullable = false,
            updatable = false,
            length = 64
    )
    private String otpHash;

    @Column(
            name = "credential_version",
            nullable = false,
            updatable = false
    )
    private long credentialVersion;

    @Column(
            name = "failed_attempts",
            nullable = false
    )
    private int failedAttempts;

    @Column(
            name = "issued_at",
            nullable = false,
            updatable = false
    )
    private Instant issuedAt;

    @Column(
            name = "expires_at",
            nullable = false,
            updatable = false
    )
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected PhoneVerificationChallenge() {
    }

    private PhoneVerificationChallenge(
            UUID id,
            UUID userAccountId,
            String phoneNumber,
            String otpHash,
            long credentialVersion,
            Instant issuedAt,
            Instant expiresAt
    ) {

        this.id = Objects.requireNonNull(id);

        this.userAccountId =
                Objects.requireNonNull(userAccountId);

        this.phoneNumber =
                Objects.requireNonNull(phoneNumber);

        this.otpHash =
                Objects.requireNonNull(otpHash);

        this.credentialVersion = credentialVersion;

        this.issuedAt =
                Objects.requireNonNull(issuedAt);

        this.expiresAt =
                Objects.requireNonNull(expiresAt);

        if (!expiresAt.isAfter(issuedAt)) {

            throw new IllegalArgumentException(
                    "OTP expiration must be after issue time"
            );
        }

        if (credentialVersion < 0) {

            throw new IllegalArgumentException(
                    "Credential version cannot be negative"
            );
        }

        this.failedAttempts = 0;
    }

    public static PhoneVerificationChallenge create(
            UUID id,
            UUID userAccountId,
            String phoneNumber,
            String otpHash,
            long credentialVersion,
            Instant issuedAt,
            Instant expiresAt
    ) {

        return new PhoneVerificationChallenge(
                id,
                userAccountId,
                phoneNumber,
                otpHash,
                credentialVersion,
                issuedAt,
                expiresAt
        );
    }

    public boolean isUsed() {

        return usedAt != null;
    }

    public boolean isRevoked() {

        return revokedAt != null;
    }

    public boolean isExpired(Instant now) {

        return !expiresAt.isAfter(now);
    }

    public boolean isActive(
            Instant now,
            int maxAttempts
    ) {

        return !isUsed()
                && !isRevoked()
                && !isExpired(now)
                && failedAttempts < maxAttempts;
    }

    public void recordFailedAttempt(
            Instant now,
            int maxAttempts
    ) {

        if (!isActive(now, maxAttempts)) {

            throw new IllegalStateException(
                    "OTP challenge is not active"
            );
        }

        failedAttempts++;

        if (failedAttempts >= maxAttempts) {

            revoke(now);
        }
    }

    public void markUsed(
            Instant now,
            int maxAttempts
    ) {

        if (!isActive(now, maxAttempts)) {

            throw new IllegalStateException(
                    "OTP challenge is not active"
            );
        }

        this.usedAt = now;
    }

    public void revoke(Instant now) {

        if (!isUsed() && !isRevoked()) {

            this.revokedAt =
                    Objects.requireNonNull(now);
        }
    }
}