package com.laptophub.laptophub_backend.auth.service;

import com.laptophub.laptophub_backend.auth.entity.RefreshSession;
import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.repository.RefreshSessionRepository;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;
import com.laptophub.laptophub_backend.enums.ErrorCode;
import com.laptophub.laptophub_backend.exception.UnauthorizedException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LogoutServiceTest {

    private static final UUID ACCOUNT_ID =
            UUID.randomUUID();

    private static final UUID SESSION_ID =
            UUID.randomUUID();

    private RefreshSessionRepository sessionRepository;
    private UserAccountRepository accountRepository;
    private LogoutService logoutService;
    private RefreshSession session;

    @BeforeEach
    void setUp() {

        sessionRepository =
                mock(RefreshSessionRepository.class);

        accountRepository =
                mock(UserAccountRepository.class);

        logoutService = new LogoutService(
                sessionRepository,
                accountRepository
        );

        session = RefreshSession.create(
                ACCOUNT_ID,
                0L,
                Instant.now().plusSeconds(604800)
        );
    }

    @Test
    void shouldRevokeCurrentSession() {

        when(sessionRepository.findByIdForUpdate(
                SESSION_ID
        )).thenReturn(Optional.of(session));

        logoutService.logout(
                ACCOUNT_ID,
                SESSION_ID
        );

        assertTrue(session.isRevoked());
        assertNotNull(session.getRevokedAt());

        verify(sessionRepository)
                .saveAndFlush(session);

        verifyNoInteractions(accountRepository);
    }

    @Test
    void shouldRejectMissingSession() {

        when(sessionRepository.findByIdForUpdate(
                SESSION_ID
        )).thenReturn(Optional.empty());

        UnauthorizedException exception = assertThrows(
                UnauthorizedException.class,
                () -> logoutService.logout(
                        ACCOUNT_ID,
                        SESSION_ID
                )
        );

        assertEquals(
                ErrorCode.INVALID_SESSION.name(),
                exception.getCode()
        );

        verify(sessionRepository, never())
                .saveAndFlush(any(RefreshSession.class));
    }

    @Test
    void shouldRejectAnotherAccountsSession() {

        when(sessionRepository.findByIdForUpdate(
                SESSION_ID
        )).thenReturn(Optional.of(session));

        assertThrows(
                UnauthorizedException.class,
                () -> logoutService.logout(
                        UUID.randomUUID(),
                        SESSION_ID
                )
        );

        assertFalse(session.isRevoked());

        verify(sessionRepository, never())
                .saveAndFlush(any(RefreshSession.class));
    }

    @Test
    void shouldNotChangeAlreadyRevokedSession() {

        session.revoke(Instant.now());

        Instant originalRevocation =
                session.getRevokedAt();

        when(sessionRepository.findByIdForUpdate(
                SESSION_ID
        )).thenReturn(Optional.of(session));

        logoutService.logout(
                ACCOUNT_ID,
                SESSION_ID
        );

        assertEquals(
                originalRevocation,
                session.getRevokedAt()
        );

        verify(sessionRepository, never())
                .saveAndFlush(any(RefreshSession.class));
    }

    @Test
    void shouldLogoutFromAllDevices() {

        UserAccount account = UserAccount.createCustomer(
                "customer@example.com",
                "mock-password-hash"
        );

        when(accountRepository.findByIdForUpdate(
                ACCOUNT_ID
        )).thenReturn(Optional.of(account));

        when(sessionRepository.existsActiveSession(
                eq(SESSION_ID),
                eq(ACCOUNT_ID),
                eq(0L),
                any(Instant.class)
        )).thenReturn(true);

        logoutService.logoutAll(
                ACCOUNT_ID,
                SESSION_ID,
                0L
        );

        assertEquals(
                1L,
                account.getCredentialVersion()
        );

        verify(accountRepository)
                .saveAndFlush(account);

        verify(sessionRepository)
                .revokeAllSessions(
                        eq(ACCOUNT_ID),
                        any(Instant.class)
                );
    }

    @Test
    void shouldRejectLogoutAllForMissingAccount() {

        when(accountRepository.findByIdForUpdate(
                ACCOUNT_ID
        )).thenReturn(Optional.empty());

        assertThrows(
                UnauthorizedException.class,
                () -> logoutService.logoutAll(
                        ACCOUNT_ID,
                        SESSION_ID,
                        0L
                )
        );

        verifyNoInteractions(sessionRepository);
    }

    @Test
    void shouldRejectLogoutAllForDisabledAccount() {

        UserAccount account = mock(UserAccount.class);

        when(account.isEnabled())
                .thenReturn(false);

        when(accountRepository.findByIdForUpdate(
                ACCOUNT_ID
        )).thenReturn(Optional.of(account));

        assertThrows(
                UnauthorizedException.class,
                () -> logoutService.logoutAll(
                        ACCOUNT_ID,
                        SESSION_ID,
                        0L
                )
        );

        verify(account, never())
                .invalidateCredentials();

        verifyNoInteractions(sessionRepository);
    }

    @Test
    void shouldRejectLogoutAllWithOldCredentialVersion() {

        UserAccount account = mock(UserAccount.class);

        when(account.isEnabled())
                .thenReturn(true);

        when(account.getCredentialVersion())
                .thenReturn(1L);

        when(accountRepository.findByIdForUpdate(
                ACCOUNT_ID
        )).thenReturn(Optional.of(account));

        assertThrows(
                UnauthorizedException.class,
                () -> logoutService.logoutAll(
                        ACCOUNT_ID,
                        SESSION_ID,
                        0L
                )
        );

        verify(account, never())
                .invalidateCredentials();

        verifyNoInteractions(sessionRepository);
    }

    @Test
    void shouldRejectLogoutAllWithInactiveSession() {

        UserAccount account = mock(UserAccount.class);

        when(account.isEnabled())
                .thenReturn(true);

        when(account.getCredentialVersion())
                .thenReturn(0L);

        when(accountRepository.findByIdForUpdate(
                ACCOUNT_ID
        )).thenReturn(Optional.of(account));

        when(sessionRepository.existsActiveSession(
                eq(SESSION_ID),
                eq(ACCOUNT_ID),
                eq(0L),
                any(Instant.class)
        )).thenReturn(false);

        assertThrows(
                UnauthorizedException.class,
                () -> logoutService.logoutAll(
                        ACCOUNT_ID,
                        SESSION_ID,
                        0L
                )
        );

        verify(account, never())
                .invalidateCredentials();

        verify(sessionRepository, never())
                .revokeAllSessions(
                        any(UUID.class),
                        any(Instant.class)
                );
    }
}