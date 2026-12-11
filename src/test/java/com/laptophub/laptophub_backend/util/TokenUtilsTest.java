package com.laptophub.laptophub_backend.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TokenUtilsTest {

    @Test
    void shouldGenerateValidToken() {

        String token = TokenUtils.generateToken();

        assertEquals(43, token.length());

        assertTrue(TokenUtils.isValidFormat(token));
    }

    @Test
    void shouldGenerateDifferentTokens() {

        assertNotEquals(
                TokenUtils.generateToken(),
                TokenUtils.generateToken()
        );
    }

    @Test
    void shouldGenerateSha256Hash() {

        String token = TokenUtils.generateToken();

        String hash = TokenUtils.hashToken(token);

        assertEquals(64, hash.length());

        assertNotEquals(token, hash);

        assertTrue(hash.matches("^[0-9a-f]{64}$"));
    }

    @Test
    void shouldGenerateConsistentHash() {

        String token = TokenUtils.generateToken();

        assertEquals(
                TokenUtils.hashToken(token),
                TokenUtils.hashToken(token)
        );
    }

    @Test
    void shouldRejectInvalidFormats() {

        assertFalse(TokenUtils.isValidFormat(null));

        assertFalse(TokenUtils.isValidFormat(""));

        assertFalse(TokenUtils.isValidFormat("invalid"));

        assertFalse(
                TokenUtils.isValidFormat("!".repeat(43))
        );
    }

    @Test
    void shouldMatchKnownSha256Digest() {

        assertEquals(
                "ba7816bf8f01cfea414140de5dae2223"
                        + "b00361a396177a9cb410ff61f20015ad",
                TokenUtils.hashToken("abc")
        );
    }
}