package com.laptophub.laptophub_backend.auth.service;
import com.laptophub.laptophub_backend.security.audit.SecurityAuditService;
import com.laptophub.laptophub_backend.auth.dto.request.RefreshTokenRequest;
import com.laptophub.laptophub_backend.auth.dto.response.RefreshTokenResponse;
import com.laptophub.laptophub_backend.auth.entity.RefreshSession;
import com.laptophub.laptophub_backend.auth.entity.RefreshToken;
import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.enums.Role;
import com.laptophub.laptophub_backend.auth.repository.RefreshSessionRepository;
import com.laptophub.laptophub_backend.auth.repository.RefreshTokenRepository;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;
import com.laptophub.laptophub_backend.enums.ErrorCode;
import com.laptophub.laptophub_backend.exception.UnauthorizedException;
import com.laptophub.laptophub_backend.security.jwt.JwtService;
import com.laptophub.laptophub_backend.security.principal.CustomUserDetails;
import com.laptophub.laptophub_backend.util.TokenUtils;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import org.mockito.Mock;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RefreshRotationServiceTest {

    private static final UUID ACCOUNT_ID =
            UUID.randomUUID();

    private static final UUID SESSION_ID =
            UUID.randomUUID();

    private RefreshSessionRepository sessionRepository;
    private RefreshTokenRepository tokenRepository;
    private UserAccountRepository accountRepository;
    private JwtService jwtService;

    private RefreshRotationService service;

    private RefreshSession session;
    private RefreshToken currentToken;
    private UserAccount account;

    private String rawToken;
    private String tokenHash;


    @BeforeEach
    void setUp() {

        sessionRepository =
                mock(RefreshSessionRepository.class);

        tokenRepository =
                mock(RefreshTokenRepository.class);

        accountRepository =
                mock(UserAccountRepository.class);

        jwtService =
                mock(JwtService.class);

        service = new RefreshRotationService(
                sessionRepository,
                tokenRepository,
                accountRepository,
                jwtService
        );

        rawToken = TokenUtils.generateToken();

        tokenHash = TokenUtils.hashToken(rawToken);

        session = RefreshSession.create(
                ACCOUNT_ID,
                0L,
                Instant.now().plus(Duration.ofDays(7))
        );

        ReflectionTestUtils.setField(
                session,
                "id",
                SESSION_ID
        );

        currentToken = RefreshToken.create(
                SESSION_ID,
                tokenHash
        );

        account = mock(UserAccount.class);

        when(account.getId())
                .thenReturn(ACCOUNT_ID);

        when(account.getEmail())
                .thenReturn("customer@example.com");

        when(account.getPasswordHash())
                .thenReturn("mock-password-hash");

        when(account.getRole())
                .thenReturn(Role.CUSTOMER);

        when(account.isEnabled())
                .thenReturn(true);

        when(account.getCredentialVersion())
                .thenReturn(0L);

        when(tokenRepository.findSessionIdByTokenHash(
                tokenHash
        )).thenReturn(Optional.of(SESSION_ID));

        when(sessionRepository.findByIdForUpdate(
                SESSION_ID
        )).thenReturn(Optional.of(session));

        when(tokenRepository.findByTokenHash(
                tokenHash
        )).thenReturn(Optional.of(currentToken));

        when(accountRepository.findById(
                ACCOUNT_ID
        )).thenReturn(Optional.of(account));

        when(jwtService.generateAccessToken(
                any(CustomUserDetails.class),
                eq(SESSION_ID)
        )).thenReturn("mock-access-token");

        when(jwtService.getAccessTokenExpirationSeconds())
                .thenReturn(900L);
    }

    @Test
    void shouldRotateValidRefreshToken() {

        RefreshTokenResponse response =
                service.refresh(validRequest());

        assertTrue(currentToken.isUsed());

        assertNotNull(currentToken.getUsedAt());

        assertEquals(
                "mock-access-token",
                response.accessToken()
        );

        assertNotEquals(
                rawToken,
                response.refreshToken()
        );

        assertTrue(
                TokenUtils.isValidFormat(
                        response.refreshToken()
                )
        );

        assertEquals(900L, response.expiresIn());

        assertEquals("Bearer", response.tokenType());

        ArgumentCaptor<RefreshToken> captor =
                ArgumentCaptor.forClass(
                        RefreshToken.class
                );

        verify(tokenRepository, times(2))
                .saveAndFlush(captor.capture());

        RefreshToken replacement =
                captor.getAllValues().get(1);

        assertEquals(
                TokenUtils.hashToken(
                        response.refreshToken()
                ),
                replacement.getTokenHash()
        );

        assertEquals(
                SESSION_ID,
                replacement.getSessionId()
        );

        assertFalse(replacement.isUsed());

        verify(jwtService)
                .generateAccessToken(
                        any(CustomUserDetails.class),
                        eq(SESSION_ID)
                );
    }

    @Test
    void shouldNotExtendSessionExpiration() {

        Instant originalExpiration =
                session.getExpiresAt();

        RefreshTokenResponse response =
                service.refresh(validRequest());

        assertEquals(
                originalExpiration,
                response.refreshTokenExpiresAt()
        );
    }

    @Test
    void shouldRejectReusedTokenAndRevokeSession() {

        currentToken.markUsed(Instant.now());

        UnauthorizedException exception =
                assertThrows(
                        UnauthorizedException.class,
                        () -> service.refresh(validRequest())
                );

        assertEquals(
                ErrorCode.INVALID_REFRESH_TOKEN.name(),
                exception.getCode()
        );

        assertTrue(session.isRevoked());

        assertNotNull(session.getRevokedAt());

        verify(sessionRepository)
                .saveAndFlush(session);

        verifyNoInteractions(jwtService);

        verify(tokenRepository, never())
                .saveAndFlush(any(RefreshToken.class));
    }

    @Test
    void shouldRejectRevokedSession() {

        session.revoke(Instant.now());

        assertThrows(
                UnauthorizedException.class,
                () -> service.refresh(validRequest())
        );

        verifyNoInteractions(
                accountRepository,
                jwtService
        );
    }

    @Test
    void shouldRejectExpiredSession() {

        ReflectionTestUtils.setField(
                session,
                "expiresAt",
                Instant.now().minusSeconds(60)
        );

        assertThrows(
                UnauthorizedException.class,
                () -> service.refresh(validRequest())
        );

        verifyNoInteractions(jwtService);
    }

    @Test
    void shouldRejectUnknownToken() {

        when(tokenRepository.findSessionIdByTokenHash(
                tokenHash
        )).thenReturn(Optional.empty());

        assertThrows(
                UnauthorizedException.class,
                () -> service.refresh(validRequest())
        );

        verifyNoInteractions(
                sessionRepository,
                accountRepository,
                jwtService
        );
    }

    @Test
    void shouldRejectInvalidTokenFormat() {

        assertThrows(
                UnauthorizedException.class,
                () -> service.refresh(
                        new RefreshTokenRequest("invalid")
                )
        );

        verifyNoInteractions(
                sessionRepository,
                tokenRepository,
                accountRepository,
                jwtService
        );
    }

    @Test
    void shouldRejectDisabledAccount() {

        when(account.isEnabled())
                .thenReturn(false);

        assertThrows(
                UnauthorizedException.class,
                () -> service.refresh(validRequest())
        );

        assertTrue(session.isRevoked());

        verify(sessionRepository)
                .saveAndFlush(session);

        verifyNoInteractions(jwtService);
    }

    @Test
    void shouldRejectChangedCredentialVersion() {

        when(account.getCredentialVersion())
                .thenReturn(1L);

        assertThrows(
                UnauthorizedException.class,
                () -> service.refresh(validRequest())
        );

        assertTrue(session.isRevoked());

        verify(sessionRepository)
                .saveAndFlush(session);

        verifyNoInteractions(jwtService);
    }

    @Test
    void shouldRejectMissingAccount() {

        when(accountRepository.findById(
                ACCOUNT_ID
        )).thenReturn(Optional.empty());

        assertThrows(
                UnauthorizedException.class,
                () -> service.refresh(validRequest())
        );

        assertTrue(session.isRevoked());

        verify(sessionRepository)
                .saveAndFlush(session);

        verifyNoInteractions(jwtService);
    }

    @Test
    void shouldLockSessionBeforeLoadingToken() {

        service.refresh(validRequest());

        InOrder order = inOrder(
                tokenRepository,
                sessionRepository
        );

        order.verify(tokenRepository)
                .findSessionIdByTokenHash(tokenHash);

        order.verify(sessionRepository)
                .findByIdForUpdate(SESSION_ID);

        order.verify(tokenRepository)
                .findByTokenHash(tokenHash);

        order.verify(tokenRepository)
                .saveAndFlush(currentToken);
    }

    @Test
    void shouldRejectMissingSession() {

        when(sessionRepository.findByIdForUpdate(
                SESSION_ID
        )).thenReturn(Optional.empty());

        assertThrows(
                UnauthorizedException.class,
                () -> service.refresh(validRequest())
        );

        verifyNoInteractions(jwtService);
    }
    @Mock
    private SecurityAuditService auditService;
    private RefreshTokenRequest validRequest() {

        return new RefreshTokenRequest(rawToken);
    }
}