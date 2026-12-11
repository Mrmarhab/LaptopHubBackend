package com.laptophub.laptophub_backend.security.jwt;

import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.repository.RefreshSessionRepository;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;
import com.laptophub.laptophub_backend.security.config.SecurityProperties;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;

import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Component
@Transactional(readOnly = true)
public class JwtAccountValidator
        implements OAuth2TokenValidator<Jwt> {

    private final UserAccountRepository accountRepository;

    private final SecurityProperties properties;

    private final RefreshSessionRepository sessionRepository;

    public JwtAccountValidator(
            UserAccountRepository accountRepository,
            SecurityProperties properties,
            RefreshSessionRepository sessionRepository
    ) {

        this.accountRepository = accountRepository;
        this.properties = properties;
        this.sessionRepository = sessionRepository;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {

        UUID accountId;

        UUID sessionId;

        String role;

        long credentialVersion;

        Instant now = Instant.now();

        try {

            // Validate audience

            if (jwt.getAudience() == null
                    || !jwt.getAudience().contains(
                    properties.jwtAudience()
            )) {

                return invalid();
            }

            // Validate token type

            if (!"access".equals(
                    jwt.getClaimAsString("token_type")
            )) {

                return invalid();
            }

            // Validate required timestamps and identifiers

            if (jwt.getSubject() == null
                    || jwt.getId() == null
                    || jwt.getIssuedAt() == null
                    || jwt.getNotBefore() == null
                    || jwt.getExpiresAt() == null) {

                return invalid();
            }

            if (jwt.getIssuedAt().isAfter(
                    now.plusSeconds(30)
            )) {

                return invalid();
            }

            if (!jwt.getExpiresAt().isAfter(
                    jwt.getIssuedAt()
            )) {

                return invalid();
            }

            if (!jwt.getExpiresAt().isAfter(
                    jwt.getNotBefore()
            )) {

                return invalid();
            }

            Duration tokenLifetime = Duration.between(
                    jwt.getIssuedAt(),
                    jwt.getExpiresAt()
            );

            if (tokenLifetime.compareTo(
                    properties.accessTokenExpiration()
            ) > 0) {

                return invalid();
            }

            // Validate account UUID

            accountId = UUID.fromString(
                    jwt.getSubject()
            );

            // Validate access token UUID

            UUID.fromString(jwt.getId());

            // Validate session UUID

            String sessionClaim =
                    jwt.getClaimAsString("sid");

            if (sessionClaim == null) {

                return invalid();
            }

            sessionId = UUID.fromString(sessionClaim);

            // Validate role

            role = jwt.getClaimAsString("role");

            if (role == null) {

                return invalid();
            }

            // Validate credential version

            Object version =
                    jwt.getClaims().get(
                            "credential_version"
                    );

            if (version instanceof Integer integer) {

                credentialVersion = integer.longValue();

            } else if (version instanceof Long longValue) {

                credentialVersion = longValue;

            } else {

                return invalid();
            }

            if (credentialVersion < 0) {

                return invalid();
            }

        } catch (IllegalArgumentException
                 | ClassCastException exception) {

            return invalid();
        }

        // Validate current account

        UserAccount account = accountRepository
                .findById(accountId)
                .orElse(null);

        if (account == null
                || !account.isEnabled()) {

            return invalid();
        }

        if (account.getCredentialVersion()
                != credentialVersion) {

            return invalid();
        }

        if (!account.getRole().name().equals(role)) {

            return invalid();
        }

        // Validate current refresh session

        boolean activeSession =
                sessionRepository.existsActiveSession(
                        sessionId,
                        accountId,
                        credentialVersion,
                        Instant.now()
                );

        if (!activeSession) {

            return invalid();
        }

        return OAuth2TokenValidatorResult.success();
    }

    private OAuth2TokenValidatorResult invalid() {

        OAuth2Error error = new OAuth2Error(
                "invalid_token",
                "Access token is invalid",
                null
        );

        return OAuth2TokenValidatorResult.failure(error);
    }
}