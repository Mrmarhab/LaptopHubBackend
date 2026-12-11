package com.laptophub.laptophub_backend.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.regex.Pattern;

public final class TokenUtils {

    private static final SecureRandom SECURE_RANDOM =
            new SecureRandom();

    private static final int TOKEN_BYTES = 32;

    private static final Pattern TOKEN_PATTERN =
            Pattern.compile("^[A-Za-z0-9_-]{43}$");

    private TokenUtils() {
    }

    public static String generateToken() {

        byte[] randomBytes =
                new byte[TOKEN_BYTES];

        SECURE_RANDOM.nextBytes(randomBytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);
    }

    public static boolean isValidFormat(
            String token
    ) {

        if (token == null
                || !TOKEN_PATTERN.matcher(token).matches()) {

            return false;
        }

        try {

            byte[] decoded =
                    Base64.getUrlDecoder().decode(token);

            return decoded.length == TOKEN_BYTES
                    && token.equals(
                    Base64.getUrlEncoder()
                            .withoutPadding()
                            .encodeToString(decoded)
            );

        } catch (IllegalArgumentException exception) {

            return false;
        }
    }

    public static String hashToken(
            String rawToken
    ) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    rawToken.getBytes(
                            StandardCharsets.UTF_8
                    )
            );

            return HexFormat.of()
                    .formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                    "SHA-256 is unavailable",
                    exception
            );
        }
    }
}