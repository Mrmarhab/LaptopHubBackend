package com.laptophub.laptophub_backend.auth.repository;

import com.laptophub.laptophub_backend.auth.entity.RefreshToken;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository
        extends JpaRepository<RefreshToken, UUID> {

    Optional<RefreshToken> findByTokenHash(
            String tokenHash
    );

    @Query("""
            SELECT token.sessionId
            FROM RefreshToken token
            WHERE token.tokenHash = :tokenHash
            """)
    Optional<UUID> findSessionIdByTokenHash(
            @Param("tokenHash") String tokenHash
    );
}