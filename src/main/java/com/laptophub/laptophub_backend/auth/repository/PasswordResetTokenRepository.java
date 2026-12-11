package com.laptophub.laptophub_backend.auth.repository;

import com.laptophub.laptophub_backend.auth.entity.PasswordResetToken;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PasswordResetTokenRepository
        extends JpaRepository<PasswordResetToken, UUID> {

    Optional<PasswordResetToken> findByTokenHash(
            String tokenHash
    );

    Optional<PasswordResetToken>
    findFirstByUserAccountIdOrderByIssuedAtDesc(
            UUID userAccountId
    );

    Optional<PasswordResetToken>
    findByUserAccountIdAndUsedAtIsNullAndRevokedAtIsNull(
            UUID userAccountId
    );

    @Query("""
            SELECT token.userAccountId
            FROM PasswordResetToken token
            WHERE token.tokenHash = :tokenHash
            """)
    Optional<UUID> findAccountIdByTokenHash(
            @Param("tokenHash") String tokenHash
    );
}