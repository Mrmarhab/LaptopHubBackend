package com.laptophub.laptophub_backend.security.service;

import com.laptophub.laptophub_backend.enums.ErrorCode;
import com.laptophub.laptophub_backend.exception.BadRequestException;
import com.laptophub.laptophub_backend.security.config.SecurityProperties;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Service
public class PasswordService {

    private final PasswordEncoder passwordEncoder;

    private final SecurityProperties securityProperties;

    public PasswordService(
            PasswordEncoder passwordEncoder,
            SecurityProperties securityProperties
    ) {
        this.passwordEncoder = passwordEncoder;
        this.securityProperties = securityProperties;
    }

    // Encode a new password
    public String encodePassword(String rawPassword) {

        validatePassword(rawPassword);

        return passwordEncoder.encode(rawPassword);
    }

    // Verify a submitted password
    public boolean matches(
            String rawPassword,
            String encodedPassword
    ) {

        if (rawPassword == null
                || rawPassword.isEmpty()
                || encodedPassword == null
                || encodedPassword.isBlank()) {

            return false;
        }

        if (rawPassword.getBytes(StandardCharsets.UTF_8).length
                > 72) {

            return false;
        }

        return passwordEncoder.matches(
                rawPassword,
                encodedPassword
        );
    }

    // Validate a new password
    public void validatePassword(String password) {

        int minLength =
                securityProperties.passwordMinLength();

        int maxBytes =
                securityProperties.passwordMaxBytes();

        if (password == null
                || password.isBlank()
                || password.codePointCount(
                0, password.length()
        ) < minLength) {

            throw new BadRequestException(
                    ErrorCode.INVALID_PASSWORD_LENGTH,
                    "Password must contain at least "
                            + minLength + " characters"
            );
        }

        int passwordBytes =
                password.getBytes(StandardCharsets.UTF_8).length;

        if (passwordBytes > maxBytes) {

            throw new BadRequestException(
                    ErrorCode.INVALID_PASSWORD_SIZE,
                    "Password must not exceed "
                            + maxBytes + " UTF-8 bytes"
            );
        }
    }

    // Check whether an existing hash needs upgrading
    public boolean needsRehash(String encodedPassword) {

        return passwordEncoder.upgradeEncoding(
                encodedPassword
        );
    }
}