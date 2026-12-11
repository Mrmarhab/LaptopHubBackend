package com.laptophub.laptophub_backend.auth.repository;

import com.laptophub.laptophub_backend.auth.entity.RefreshSession;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshSessionRepository
        extends JpaRepository<RefreshSession, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT session
            FROM RefreshSession session
            WHERE session.id = :id
            """)
    Optional<RefreshSession> findByIdForUpdate(
            @Param("id") UUID id
    );

    @Query("""
            SELECT CASE WHEN COUNT(session) > 0
                        THEN true ELSE false END
            FROM RefreshSession session
            WHERE session.id = :sessionId
              AND session.userAccountId = :accountId
              AND session.credentialVersion = :credentialVersion
              AND session.revokedAt IS NULL
              AND session.expiresAt > :now
            """)
    boolean existsActiveSession(
            @Param("sessionId") UUID sessionId,
            @Param("accountId") UUID accountId,
            @Param("credentialVersion") long credentialVersion,
            @Param("now") Instant now
    );

    @Modifying(
            flushAutomatically = true,
            clearAutomatically = true
    )
    @Query("""
            UPDATE RefreshSession session
            SET session.revokedAt = :now,
                session.updatedAt = :now,
                session.version = session.version + 1
            WHERE session.userAccountId = :accountId
              AND session.revokedAt IS NULL
            """)
    int revokeAllSessions(
            @Param("accountId") UUID accountId,
            @Param("now") Instant now
    );
}