package com.laptophub.laptophub_backend.security.service;

import com.laptophub.laptophub_backend.enums.ErrorCode;
import com.laptophub.laptophub_backend.exception.BadRequestException;
import com.laptophub.laptophub_backend.security.config.SecurityProperties;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class PasswordServiceTest {

    private PasswordService passwordService;

    private static final String VALID_PASSWORD =
            "MyLaptopPassword@2026";

    @BeforeEach
    void setUp() {

        SecurityProperties properties =
                new SecurityProperties(
                        10,
                        15,
                        72,
                        "laptophub",
                        "laptophub-api",
                        Duration.ofMinutes(15),
                        Duration.ofDays(7),
                        6,
                        Duration.ofMinutes(5),
                        5,
                        Duration.ofSeconds(60),
                        Duration.ofHours(24),
                        Duration.ofMinutes(15),
                        5,
                        Duration.ofMinutes(15)
                );

        passwordService = new PasswordService(
                new BCryptPasswordEncoder(
                        properties.bcryptStrength()
                ),
                properties
        );
    }

    @Test
    void shouldEncodePassword() {

        String hash =
                passwordService.encodePassword(VALID_PASSWORD);

        assertNotNull(hash);
        assertNotEquals(VALID_PASSWORD, hash);
        assertEquals(60, hash.length());
        assertTrue(hash.startsWith("$2a$10$"));
    }

    @Test
    void shouldMatchCorrectPassword() {

        String hash =
                passwordService.encodePassword(VALID_PASSWORD);

        assertTrue(
                passwordService.matches(VALID_PASSWORD, hash)
        );
    }

    @Test
    void shouldRejectIncorrectPassword() {

        String hash =
                passwordService.encodePassword(VALID_PASSWORD);

        assertFalse(
                passwordService.matches(
                        "IncorrectPassword123",
                        hash
                )
        );
    }

    @Test
    void shouldGenerateDifferentHashes() {

        String firstHash =
                passwordService.encodePassword(VALID_PASSWORD);

        String secondHash =
                passwordService.encodePassword(VALID_PASSWORD);

        assertNotEquals(firstHash, secondHash);

        assertTrue(
                passwordService.matches(
                        VALID_PASSWORD,
                        firstHash
                )
        );

        assertTrue(
                passwordService.matches(
                        VALID_PASSWORD,
                        secondHash
                )
        );
    }

    @Test
    void shouldRejectShortPassword() {

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> passwordService.encodePassword("Short123")
        );

        assertEquals(
                ErrorCode.INVALID_PASSWORD_LENGTH.name(),
                exception.getCode()
        );
    }

    @Test
    void shouldRejectNullPassword() {

        assertThrows(
                BadRequestException.class,
                () -> passwordService.encodePassword(null)
        );
    }

    @Test
    void shouldRejectBlankPassword() {

        assertThrows(
                BadRequestException.class,
                () -> passwordService.encodePassword(" ".repeat(20))
        );
    }

    @Test
    void shouldRejectPasswordOver72Bytes() {

        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> passwordService.encodePassword(
                        "a".repeat(73)
                )
        );

        assertEquals(
                ErrorCode.INVALID_PASSWORD_SIZE.name(),
                exception.getCode()
        );
    }

    @Test
    void shouldAccept72BytePassword() {

        assertDoesNotThrow(
                () -> passwordService.encodePassword(
                        "a".repeat(72)
                )
        );
    }

    @Test
    void shouldRejectOversizedUnicodePassword() {

        String password = "😀".repeat(20);

        assertThrows(
                BadRequestException.class,
                () -> passwordService.encodePassword(password)
        );
    }

    @Test
    void shouldRejectOversizedPasswordDuringMatching() {

        String password = "a".repeat(72);

        String hash =
                passwordService.encodePassword(password);

        assertFalse(
                passwordService.matches(password + "b", hash)
        );
    }

    @Test
    void shouldDetectOutdatedHashStrength() {

        BCryptPasswordEncoder oldEncoder =
                new BCryptPasswordEncoder(8);

        String oldHash =
                oldEncoder.encode(VALID_PASSWORD);

        assertTrue(
                passwordService.needsRehash(oldHash)
        );
    }

    @Test
    void shouldNotRequireRehashForCurrentStrength() {

        String hash =
                passwordService.encodePassword(VALID_PASSWORD);

        assertFalse(
                passwordService.needsRehash(hash)
        );
    }
}