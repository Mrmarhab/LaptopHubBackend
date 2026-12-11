package com.laptophub.laptophub_backend.auth.entity;

import com.laptophub.laptophub_backend.entity.BaseEntity;

import jakarta.persistence.*;

import lombok.Getter;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Getter
@Entity
@Table(
        name = "email_verification_tokens",
        schema = "laptophub"
)
public class EmailVerificationToken extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(
            name = "id",
            nullable = false,
            updatable = false
    )
    private UUID id;

    @Column(
            name = "user_account_id",
            nullable = false,
            updatable = false
    )
    private UUID userAccountId;

    @Column(
            name = "email",
            nullable = false,
            length = 254,
            updatable = false
    )
    private String email;

    @Column(
            name = "token_hash",
            nullable = false,
            unique = true,
            length = 64,
            updatable = false
    )
    private String tokenHash;

    @Column(
            name = "credential_version",
            nullable = false,
            updatable = false
    )
    private long credentialVersion;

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

    protected EmailVerificationToken() {
    }

    private EmailVerificationToken(
            UUID userAccountId,
            String email,
            String tokenHash,
            long credentialVersion,
            Instant expiresAt
    ) {

        this.userAccountId =
                Objects.requireNonNull(userAccountId);

        this.email =
                Objects.requireNonNull(email);

        this.tokenHash =
                Objects.requireNonNull(tokenHash);

        this.credentialVersion =
                credentialVersion;

        this.expiresAt =
                Objects.requireNonNull(expiresAt);
    }

    public static EmailVerificationToken create(
            UUID userAccountId,
            String email,
            String tokenHash,
            long credentialVersion,
            Instant expiresAt
    ) {

        return new EmailVerificationToken(
                userAccountId,
                email,
                tokenHash,
                credentialVersion,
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

    public boolean isActive(Instant now) {

        return !isUsed()
                && !isRevoked()
                && !isExpired(now);
    }

    public void markUsed(Instant now) {

        Objects.requireNonNull(now);

        if (!isActive(now)) {

            throw new IllegalStateException(
                    "Verification token is inactive"
            );
        }

        this.usedAt = now;
    }

    public void revoke(Instant now) {

        Objects.requireNonNull(now);

        if (!isUsed() && !isRevoked()) {

            this.revokedAt = now;
        }
    }
}