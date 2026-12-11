package com.laptophub.laptophub_backend.security.jwt;

import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.enums.Role;
import com.laptophub.laptophub_backend.auth.repository.RefreshSessionRepository;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;
import com.laptophub.laptophub_backend.security.config.SecurityProperties;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtSessionValidationTest {

    private static final UUID ACCOUNT_ID =
            UUID.randomUUID();

    private static final UUID SESSION_ID =
            UUID.randomUUID();

    private UserAccountRepository accountRepository;
    private RefreshSessionRepository sessionRepository;
    private JwtAccountValidator validator;
    private UserAccount account;

    @BeforeEach
    void setUp() {

        accountRepository =
                mock(UserAccountRepository.class);

        sessionRepository =
                mock(RefreshSessionRepository.class);

        SecurityProperties properties =
                mock(SecurityProperties.class);

        when(properties.jwtAudience())
                .thenReturn("laptophub-api");

        when(properties.accessTokenExpiration())
                .thenReturn(Duration.ofMinutes(15));

        validator = new JwtAccountValidator(
                accountRepository,
                properties,
                sessionRepository
        );

        account = mock(UserAccount.class);

        when(account.isEnabled())
                .thenReturn(true);

        when(account.getRole())
                .thenReturn(Role.CUSTOMER);

        when(account.getCredentialVersion())
                .thenReturn(0L);

        when(accountRepository.findById(
                ACCOUNT_ID
        )).thenReturn(Optional.of(account));
    }

    @Test
    void shouldAcceptActiveSession() {

        when(sessionRepository.existsActiveSession(
                eq(SESSION_ID),
                eq(ACCOUNT_ID),
                eq(0L),
                any(Instant.class)
        )).thenReturn(true);

        assertFalse(
                validator.validate(
                        createJwt(SESSION_ID.toString())
                ).hasErrors()
        );
    }

    @Test
    void shouldRejectRevokedSession() {

        when(sessionRepository.existsActiveSession(
                eq(SESSION_ID),
                eq(ACCOUNT_ID),
                eq(0L),
                any(Instant.class)
        )).thenReturn(false);

        assertTrue(
                validator.validate(
                        createJwt(SESSION_ID.toString())
                ).hasErrors()
        );
    }

    @Test
    void shouldRejectMissingSessionClaim() {

        assertTrue(
                validator.validate(
                        createJwt(null)
                ).hasErrors()
        );

        verifyNoInteractions(sessionRepository);
    }

    @Test
    void shouldRejectInvalidSessionUuid() {

        assertTrue(
                validator.validate(
                        createJwt("invalid-uuid")
                ).hasErrors()
        );

        verifyNoInteractions(sessionRepository);
    }

    @Test
    void shouldRejectChangedCredentialVersion() {

        when(account.getCredentialVersion())
                .thenReturn(1L);

        assertTrue(
                validator.validate(
                        createJwt(SESSION_ID.toString())
                ).hasErrors()
        );

        verifyNoInteractions(sessionRepository);
    }

    @Test
    void shouldCheckSessionAgainstAuthenticatedAccount() {

        when(sessionRepository.existsActiveSession(
                eq(SESSION_ID),
                eq(ACCOUNT_ID),
                eq(0L),
                any(Instant.class)
        )).thenReturn(true);

        assertFalse(
                validator.validate(
                        createJwt(SESSION_ID.toString())
                ).hasErrors()
        );

        verify(sessionRepository)
                .existsActiveSession(
                        eq(SESSION_ID),
                        eq(ACCOUNT_ID),
                        eq(0L),
                        any(Instant.class)
                );
    }

    private Jwt createJwt(String sessionId) {

        Instant now = Instant.now();

        Jwt.Builder builder = Jwt.withTokenValue(
                        "mock-token"
                )

                .header("alg", "RS256")

                .claim("iss", "laptophub")

                .subject(ACCOUNT_ID.toString())

                .audience(List.of("laptophub-api"))

                .issuedAt(now)

                .expiresAt(now.plusSeconds(900))

                .claim("nbf", now)

                .claim(
                        "jti",
                        UUID.randomUUID().toString()
                )

                .claim("role", "CUSTOMER")

                .claim("credential_version", 0L)

                .claim("token_type", "access");

        if (sessionId != null) {

            builder.claim("sid", sessionId);
        }

        return builder.build();
    }
}