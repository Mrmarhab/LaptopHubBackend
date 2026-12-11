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
        name = "password_reset_tokens",
        schema = "laptophub"
)
public class PasswordResetToken extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_account_id",
            nullable = false, updatable = false)
    private UUID userAccountId;

    @Column(nullable = false,
            updatable = false, length = 254)
    private String email;

    @Column(name = "token_hash",
            nullable = false,
            updatable = false,
            length = 64,
            unique = true)
    private String tokenHash;

    @Column(name = "credential_version",
            nullable = false, updatable = false)
    private long credentialVersion;

    @Column(name = "issued_at",
            nullable = false, updatable = false)
    private Instant issuedAt;

    @Column(name = "expires_at",
            nullable = false, updatable = false)
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected PasswordResetToken() {
    }

    private PasswordResetToken(
            UUID accountId,
            String email,
            String tokenHash,
            long credentialVersion,
            Instant issuedAt,
            Instant expiresAt
    ) {

        this.userAccountId =
                Objects.requireNonNull(accountId);

        this.email =
                Objects.requireNonNull(email);

        this.tokenHash =
                Objects.requireNonNull(tokenHash);

        this.issuedAt =
                Objects.requireNonNull(issuedAt);

        this.expiresAt =
                Objects.requireNonNull(expiresAt);

        if (!expiresAt.isAfter(issuedAt)) {

            throw new IllegalArgumentException(
                    "Invalid expiration"
            );
        }

        if (credentialVersion < 0) {

            throw new IllegalArgumentException(
                    "Invalid credential version"
            );
        }

        this.credentialVersion = credentialVersion;
    }

    public static PasswordResetToken create(
            UUID accountId,
            String email,
            String tokenHash,
            long credentialVersion,
            Instant issuedAt,
            Instant expiresAt
    ) {

        return new PasswordResetToken(
                accountId,
                email,
                tokenHash,
                credentialVersion,
                issuedAt,
                expiresAt
        );
    }

    public boolean isActive(Instant now) {

        return usedAt == null
                && revokedAt == null
                && expiresAt.isAfter(now);
    }

    public void markUsed(Instant now) {

        if (!isActive(now)) {

            throw new IllegalStateException(
                    "Reset token is inactive"
            );
        }

        usedAt = now;
    }

    public void revoke(Instant now) {

        if (usedAt == null && revokedAt == null) {

            revokedAt = Objects.requireNonNull(now);
        }
    }
}