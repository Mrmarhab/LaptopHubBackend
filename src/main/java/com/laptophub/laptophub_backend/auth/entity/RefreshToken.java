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
        name = "refresh_tokens",
        schema = "laptophub"
)
public class RefreshToken extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(
            name = "id",
            nullable = false,
            updatable = false
    )
    private UUID id;

    @Column(
            name = "session_id",
            nullable = false,
            updatable = false
    )
    private UUID sessionId;

    @Column(
            name = "token_hash",
            nullable = false,
            unique = true,
            length = 64,
            updatable = false
    )
    private String tokenHash;

    @Column(name = "used_at")
    private Instant usedAt;

    protected RefreshToken() {
    }

    private RefreshToken(
            UUID sessionId,
            String tokenHash
    ) {

        this.sessionId =
                Objects.requireNonNull(sessionId);

        this.tokenHash =
                Objects.requireNonNull(tokenHash);
    }

    public static RefreshToken create(
            UUID sessionId,
            String tokenHash
    ) {

        return new RefreshToken(
                sessionId,
                tokenHash
        );
    }

    public boolean isUsed() {

        return usedAt != null;
    }

    public void markUsed(Instant now) {

        if (isUsed()) {

            throw new IllegalStateException(
                    "Refresh token has already been used"
            );
        }

        this.usedAt =
                Objects.requireNonNull(now);
    }
}