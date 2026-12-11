package com.laptophub.laptophub_backend.security.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Service
public class OtpService {

    private static final String HMAC_ALGORITHM =
            "HmacSHA256";

    private static final SecureRandom RANDOM =
            new SecureRandom();

    private final SecretKeySpec secretKey;

    public OtpService(
            @Value("${app.security.otp-hmac-key}")
            String encodedKey
    ) {

        byte[] keyBytes;

        try {

            keyBytes = Base64.getDecoder()
                    .decode(encodedKey);

        } catch (IllegalArgumentException exception) {

            throw new IllegalArgumentException(
                    "OTP HMAC key must be valid Base64",
                    exception
            );
        }

        if (keyBytes.length != 32) {

            throw new IllegalArgumentException(
                    "OTP HMAC key must contain exactly 32 bytes"
            );
        }

        this.secretKey = new SecretKeySpec(
                keyBytes,
                HMAC_ALGORITHM
        );
    }

    // ================================================
    // GENERATE SECURE OTP
    // ================================================

    public String generateOtp() {

        int number = RANDOM.nextInt(1_000_000);

        return String.format(
                Locale.ROOT,
                "%06d",
                number
        );
    }

    // ================================================
    // VALIDATE OTP FORMAT
    // ================================================

    public boolean isValidFormat(String otp) {

        return otp != null
                && otp.matches("^[0-9]{6}$");
    }

    // ================================================
    // PROTECT OTP USING HMAC-SHA256
    // ================================================

    public String hashOtp(
            UUID challengeId,
            String otp
    ) {

        Objects.requireNonNull(challengeId);

        if (!isValidFormat(otp)) {

            throw new IllegalArgumentException(
                    "Invalid OTP format"
            );
        }

        try {

            Mac mac = Mac.getInstance(
                    HMAC_ALGORITHM
            );

            mac.init(secretKey);

            String payload =
                    "phone-verification:v1:"
                            + challengeId
                            + ":"
                            + otp;

            byte[] digest = mac.doFinal(
                    payload.getBytes(
                            StandardCharsets.UTF_8
                    )
            );

            return HexFormat.of()
                    .formatHex(digest);

        } catch (GeneralSecurityException exception) {

            throw new IllegalStateException(
                    "Unable to protect OTP",
                    exception
            );
        }
    }

    // ================================================
    // VERIFY OTP DIGEST
    // ================================================

    public boolean matches(
            UUID challengeId,
            String rawOtp,
            String storedHash
    ) {

        if (challengeId == null
                || !isValidFormat(rawOtp)
                || storedHash == null
                || !storedHash.matches("^[0-9a-f]{64}$")) {

            return false;
        }

        String calculatedHash =
                hashOtp(challengeId, rawOtp);

        return MessageDigest.isEqual(

                HexFormat.of().parseHex(
                        calculatedHash
                ),

                HexFormat.of().parseHex(
                        storedHash
                )
        );
    }
}