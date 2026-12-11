package com.laptophub.laptophub_backend.auth.service;

import com.laptophub.laptophub_backend.auth.entity.RefreshSession;
import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.repository.RefreshSessionRepository;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;
import com.laptophub.laptophub_backend.enums.ErrorCode;
import com.laptophub.laptophub_backend.exception.UnauthorizedException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class LogoutService {

    private final RefreshSessionRepository sessionRepository;

    private final UserAccountRepository accountRepository;

    public LogoutService(
            RefreshSessionRepository sessionRepository,
            UserAccountRepository accountRepository
    ) {

        this.sessionRepository = sessionRepository;

        this.accountRepository = accountRepository;
    }

    // ================================================
    // LOGOUT FROM CURRENT DEVICE
    // ================================================

    @Transactional
    public void logout(
            UUID accountId,
            UUID sessionId
    ) {

        RefreshSession session = sessionRepository
                .findByIdForUpdate(sessionId)
                .orElseThrow(this::invalidSession);

        if (!session.getUserAccountId()
                .equals(accountId)) {

            throw invalidSession();
        }

        // Already revoked: no additional update required

        if (session.isRevoked()) {

            return;
        }

        session.revoke(Instant.now());

        sessionRepository.saveAndFlush(session);
    }

    // ================================================
    // LOGOUT FROM ALL DEVICES
    // ================================================

    @Transactional
    public void logoutAll(
            UUID accountId,
            UUID sessionId,
            long credentialVersion
    ) {

        UserAccount account = accountRepository
                .findByIdForUpdate(accountId)
                .orElseThrow(this::invalidSession);

        if (!account.isEnabled()
                || account.getCredentialVersion()
                != credentialVersion) {

            throw invalidSession();
        }

        boolean activeSession =
                sessionRepository.existsActiveSession(
                        sessionId,
                        accountId,
                        credentialVersion,
                        Instant.now()
                );

        if (!activeSession) {

            throw invalidSession();
        }

        // Invalidate existing account credentials

        account.invalidateCredentials();

        accountRepository.saveAndFlush(account);

        // Revoke all existing sessions

        sessionRepository.revokeAllSessions(
                accountId,
                Instant.now()
        );
    }

    private UnauthorizedException invalidSession() {

        return new UnauthorizedException(
                ErrorCode.INVALID_SESSION,
                "Authentication session is invalid"
        );
    }
}