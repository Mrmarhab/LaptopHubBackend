package com.laptophub.laptophub_backend.security.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class OtpServiceTest {

    private OtpService otpService;

    private UUID challengeId;

    private static final String TEST_SECRET =
            Base64.getEncoder().encodeToString(
                    "0123456789abcdef0123456789abcdef"
                            .getBytes(
                                    StandardCharsets.UTF_8
                            )
            );

    @BeforeEach
    void setUp() {

        otpService = new OtpService(TEST_SECRET);

        challengeId = UUID.randomUUID();
    }

    @Test
    void shouldGenerateSixDigitOtp() {

        String otp = otpService.generateOtp();

        assertNotNull(otp);

        assertEquals(6, otp.length());

        assertTrue(
                otp.matches("[0-9]{6}")
        );
    }

    @Test
    void shouldAlwaysGenerateValidOtpFormat() {

        for (int i = 0; i < 100; i++) {

            String otp = otpService.generateOtp();

            assertTrue(
                    otpService.isValidFormat(otp)
            );
        }
    }

    @Test
    void shouldAcceptOtpStartingWithZero() {

        assertTrue(
                otpService.isValidFormat("012345")
        );

        assertTrue(
                otpService.isValidFormat("000000")
        );
    }

    @Test
    void shouldRejectNullAndBlankOtp() {

        assertFalse(
                otpService.isValidFormat(null)
        );

        assertFalse(
                otpService.isValidFormat("")
        );

        assertFalse(
                otpService.isValidFormat("      ")
        );
    }

    @Test
    void shouldRejectInvalidOtpLength() {

        assertFalse(
                otpService.isValidFormat("12345")
        );

        assertFalse(
                otpService.isValidFormat("1234567")
        );
    }

    @Test
    void shouldRejectNonNumericOtp() {

        assertFalse(
                otpService.isValidFormat("abc123")
        );

        assertFalse(
                otpService.isValidFormat("12 456")
        );

        assertFalse(
                otpService.isValidFormat("-12345")
        );
    }

    @Test
    void shouldGenerateSha256LengthDigest() {

        String hash = otpService.hashOtp(
                challengeId,
                "123456"
        );

        assertNotNull(hash);

        assertEquals(
                64,
                hash.length()
        );

        assertTrue(
                hash.matches("[a-f0-9]{64}")
        );

        assertNotEquals(
                "123456",
                hash
        );
    }

    @Test
    void shouldGenerateSameHashForSameChallengeAndOtp() {

        String firstHash = otpService.hashOtp(
                challengeId,
                "123456"
        );

        String secondHash = otpService.hashOtp(
                challengeId,
                "123456"
        );

        assertEquals(
                firstHash,
                secondHash
        );
    }

    @Test
    void shouldGenerateDifferentHashForDifferentOtp() {

        String firstHash = otpService.hashOtp(
                challengeId,
                "123456"
        );

        String secondHash = otpService.hashOtp(
                challengeId,
                "654321"
        );

        assertNotEquals(
                firstHash,
                secondHash
        );
    }

    @Test
    void shouldGenerateDifferentHashForDifferentChallenge() {

        String firstHash = otpService.hashOtp(
                challengeId,
                "123456"
        );

        String secondHash = otpService.hashOtp(
                UUID.randomUUID(),
                "123456"
        );

        assertNotEquals(
                firstHash,
                secondHash
        );
    }
}