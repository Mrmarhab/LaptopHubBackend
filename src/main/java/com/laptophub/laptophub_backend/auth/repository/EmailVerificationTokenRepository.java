package com.laptophub.laptophub_backend.auth.repository;

import com.laptophub.laptophub_backend.auth.entity.EmailVerificationToken;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmailVerificationTokenRepository
        extends JpaRepository<EmailVerificationToken, UUID> {

    Optional<EmailVerificationToken> findByTokenHash(
            String tokenHash
    );

    Optional<EmailVerificationToken>
    findFirstByUserAccountIdOrderByCreatedAtDesc(
            UUID userAccountId
    );

    List<EmailVerificationToken>
    findAllByUserAccountIdAndUsedAtIsNullAndRevokedAtIsNull(
            UUID userAccountId
    );

    @Query("""
            SELECT token.userAccountId
            FROM EmailVerificationToken token
            WHERE token.tokenHash = :tokenHash
            """)
    Optional<UUID> findAccountIdByTokenHash(
            @Param("tokenHash") String tokenHash
    );
}