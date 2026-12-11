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
        name = "refresh_sessions",
        schema = "laptophub"
)
public class RefreshSession extends BaseEntity {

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

    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected RefreshSession() {
    }

    private RefreshSession(
            UUID userAccountId,
            long credentialVersion,
            Instant expiresAt
    ) {

        this.userAccountId =
                Objects.requireNonNull(userAccountId);

        this.credentialVersion = credentialVersion;

        this.expiresAt =
                Objects.requireNonNull(expiresAt);
    }

    public static RefreshSession create(
            UUID userAccountId,
            long credentialVersion,
            Instant expiresAt
    ) {

        return new RefreshSession(
                userAccountId,
                credentialVersion,
                expiresAt
        );
    }

    public boolean isExpired(Instant now) {

        return !expiresAt.isAfter(now);
    }

    public boolean isRevoked() {

        return revokedAt != null;
    }

    public boolean isActive(Instant now) {

        return !isRevoked() && !isExpired(now);
    }

    public void revoke(Instant now) {

        if (revokedAt == null) {

            this.revokedAt =
                    Objects.requireNonNull(now);
        }
    }
}