package com.laptophub.laptophub_backend.auth.service;

import com.laptophub.laptophub_backend.auth.entity.RefreshSession;
import com.laptophub.laptophub_backend.auth.entity.RefreshToken;
import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.repository.RefreshSessionRepository;
import com.laptophub.laptophub_backend.auth.repository.RefreshTokenRepository;
import com.laptophub.laptophub_backend.security.config.SecurityProperties;
import com.laptophub.laptophub_backend.util.TokenUtils;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentCaptor;

import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RefreshTokenServiceTest {

    private static final UUID ACCOUNT_ID =
            UUID.randomUUID();

    private static final UUID SESSION_ID =
            UUID.randomUUID();

    private RefreshSessionRepository sessionRepository;
    private RefreshTokenRepository tokenRepository;
    private RefreshTokenService service;
    private UserAccount account;

    @BeforeEach
    void setUp() {

        sessionRepository =
                mock(RefreshSessionRepository.class);

        tokenRepository =
                mock(RefreshTokenRepository.class);

        SecurityProperties properties =
                mock(SecurityProperties.class);

        when(properties.refreshTokenExpiration())
                .thenReturn(Duration.ofDays(7));

        service = new RefreshTokenService(
                sessionRepository,
                tokenRepository,
                properties
        );

        account = mock(UserAccount.class);

        when(account.getId())
                .thenReturn(ACCOUNT_ID);

        when(account.isEnabled())
                .thenReturn(true);

        when(account.getCredentialVersion())
                .thenReturn(0L);
    }

    @Test
    void shouldCreateRefreshSession() {

        prepareSessionSave();

        RefreshTokenService.IssuedRefreshToken result =
                service.createSession(account);

        assertTrue(
                TokenUtils.isValidFormat(result.token())
        );

        assertEquals(
                SESSION_ID,
                result.sessionId()
        );

        ArgumentCaptor<RefreshSession> sessionCaptor =
                ArgumentCaptor.forClass(
                        RefreshSession.class
                );

        verify(sessionRepository)
                .saveAndFlush(sessionCaptor.capture());

        RefreshSession storedSession =
                sessionCaptor.getValue();

        assertEquals(
                ACCOUNT_ID,
                storedSession.getUserAccountId()
        );

        assertEquals(
                0L,
                storedSession.getCredentialVersion()
        );

        assertEquals(
                storedSession.getExpiresAt(),
                result.expiresAt()
        );

        assertFalse(storedSession.isRevoked());

        ArgumentCaptor<RefreshToken> tokenCaptor =
                ArgumentCaptor.forClass(
                        RefreshToken.class
                );

        verify(tokenRepository)
                .saveAndFlush(tokenCaptor.capture());

        RefreshToken storedToken =
                tokenCaptor.getValue();

        assertEquals(
                SESSION_ID,
                storedToken.getSessionId()
        );

        assertEquals(
                TokenUtils.hashToken(result.token()),
                storedToken.getTokenHash()
        );

        assertNotEquals(
                result.token(),
                storedToken.getTokenHash()
        );

        assertFalse(storedToken.isUsed());
    }

    @Test
    void shouldExpireAfterSevenDays() {

        prepareSessionSave();

        Instant before = Instant.now();

        RefreshTokenService.IssuedRefreshToken result =
                service.createSession(account);

        Instant after = Instant.now();

        assertFalse(
                result.expiresAt().isBefore(
                        before.plus(Duration.ofDays(7))
                )
        );

        assertFalse(
                result.expiresAt().isAfter(
                        after.plus(Duration.ofDays(7))
                )
        );
    }

    @Test
    void shouldRejectDisabledAccount() {

        when(account.isEnabled())
                .thenReturn(false);

        assertThrows(
                IllegalStateException.class,
                () -> service.createSession(account)
        );

        verifyNoInteractions(
                sessionRepository,
                tokenRepository
        );
    }

    private void prepareSessionSave() {

        when(sessionRepository.saveAndFlush(
                any(RefreshSession.class)
        )).thenAnswer(invocation -> {

            RefreshSession session =
                    invocation.getArgument(0);

            ReflectionTestUtils.setField(
                    session,
                    "id",
                    SESSION_ID
            );

            return session;
        });
    }
}