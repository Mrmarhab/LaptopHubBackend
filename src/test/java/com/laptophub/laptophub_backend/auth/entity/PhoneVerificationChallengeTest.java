package com.laptophub.laptophub_backend.auth.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PhoneVerificationChallengeTest {

    private UUID challengeId;

    private UUID accountId;

    private Instant issuedAt;

    private Instant expiresAt;

    private PhoneVerificationChallenge challenge;

    private static final int MAX_ATTEMPTS = 5;

    private static final String PHONE_NUMBER =
            "+94771234567";

    private static final String OTP_HASH =
            "a".repeat(64);

    @BeforeEach
    void setUp() {

        challengeId = UUID.randomUUID();

        accountId = UUID.randomUUID();

        issuedAt = Instant.now();

        expiresAt = issuedAt.plusSeconds(300);

        challenge = PhoneVerificationChallenge.create(
                challengeId,
                accountId,
                PHONE_NUMBER,
                OTP_HASH,
                0L,
                issuedAt,
                expiresAt
        );
    }

    @Test
    void shouldCreateChallengeSuccessfully() {

        assertEquals(challengeId, challenge.getId());

        assertEquals(
                accountId,
                challenge.getUserAccountId()
        );

        assertEquals(
                PHONE_NUMBER,
                challenge.getPhoneNumber()
        );

        assertEquals(
                OTP_HASH,
                challenge.getOtpHash()
        );

        assertEquals(
                0L,
                challenge.getCredentialVersion()
        );

        assertEquals(
                0,
                challenge.getFailedAttempts()
        );

        assertEquals(
                issuedAt,
                challenge.getIssuedAt()
        );

        assertEquals(
                expiresAt,
                challenge.getExpiresAt()
        );

        assertNull(challenge.getUsedAt());

        assertNull(challenge.getRevokedAt());
    }

    @Test
    void shouldBeActiveWhenCreated() {

        assertTrue(
                challenge.isActive(
                        issuedAt.plusSeconds(1),
                        MAX_ATTEMPTS
                )
        );
    }

    @Test
    void shouldExpireAtExpirationTime() {

        assertTrue(
                challenge.isExpired(expiresAt)
        );

        assertFalse(
                challenge.isActive(
                        expiresAt,
                        MAX_ATTEMPTS
                )
        );
    }

    @Test
    void shouldRecordFailedAttempt() {

        challenge.recordFailedAttempt(
                issuedAt.plusSeconds(1),
                MAX_ATTEMPTS
        );

        assertEquals(
                1,
                challenge.getFailedAttempts()
        );

        assertFalse(challenge.isRevoked());
    }

    @Test
    void shouldRevokeAfterMaximumFailedAttempts() {

        Instant now = issuedAt.plusSeconds(10);

        for (int i = 0; i < MAX_ATTEMPTS; i++) {

            challenge.recordFailedAttempt(
                    now,
                    MAX_ATTEMPTS
            );
        }

        assertEquals(
                MAX_ATTEMPTS,
                challenge.getFailedAttempts()
        );

        assertTrue(challenge.isRevoked());

        assertEquals(
                now,
                challenge.getRevokedAt()
        );

        assertFalse(
                challenge.isActive(
                        now,
                        MAX_ATTEMPTS
                )
        );
    }

    @Test
    void shouldRejectFailedAttemptAfterRevocation() {

        Instant now = issuedAt.plusSeconds(10);

        challenge.revoke(now);

        assertThrows(
                IllegalStateException.class,
                () -> challenge.recordFailedAttempt(
                        now,
                        MAX_ATTEMPTS
                )
        );
    }

    @Test
    void shouldMarkChallengeAsUsed() {

        Instant now = issuedAt.plusSeconds(10);

        challenge.markUsed(
                now,
                MAX_ATTEMPTS
        );

        assertTrue(challenge.isUsed());

        assertEquals(
                now,
                challenge.getUsedAt()
        );

        assertFalse(
                challenge.isActive(
                        now,
                        MAX_ATTEMPTS
                )
        );
    }

    @Test
    void shouldRejectAlreadyUsedChallenge() {

        Instant now = issuedAt.plusSeconds(10);

        challenge.markUsed(
                now,
                MAX_ATTEMPTS
        );

        assertThrows(
                IllegalStateException.class,
                () -> challenge.markUsed(
                        now,
                        MAX_ATTEMPTS
                )
        );
    }

    @Test
    void shouldRejectExpiredChallenge() {

        assertThrows(
                IllegalStateException.class,
                () -> challenge.markUsed(
                        expiresAt,
                        MAX_ATTEMPTS
                )
        );
    }

    @Test
    void shouldRevokeChallengeSuccessfully() {

        Instant now = issuedAt.plusSeconds(10);

        challenge.revoke(now);

        assertTrue(challenge.isRevoked());

        assertEquals(
                now,
                challenge.getRevokedAt()
        );

        // Repeated revocation must not change timestamp.

        challenge.revoke(now.plusSeconds(5));

        assertEquals(
                now,
                challenge.getRevokedAt()
        );
    }

    @Test
    void shouldRejectInvalidExpiration() {

        assertThrows(
                IllegalArgumentException.class,
                () -> PhoneVerificationChallenge.create(
                        challengeId,
                        accountId,
                        PHONE_NUMBER,
                        OTP_HASH,
                        0L,
                        issuedAt,
                        issuedAt
                )
        );
    }

    @Test
    void shouldRejectNegativeCredentialVersion() {

        assertThrows(
                IllegalArgumentException.class,
                () -> PhoneVerificationChallenge.create(
                        challengeId,
                        accountId,
                        PHONE_NUMBER,
                        OTP_HASH,
                        -1L,
                        issuedAt,
                        expiresAt
                )
        );
    }
}