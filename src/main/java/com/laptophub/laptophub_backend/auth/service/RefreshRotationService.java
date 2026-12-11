package com.laptophub.laptophub_backend.auth.service;

import com.laptophub.laptophub_backend.auth.dto.request.RefreshTokenRequest;
import com.laptophub.laptophub_backend.auth.dto.response.RefreshTokenResponse;
import com.laptophub.laptophub_backend.auth.entity.RefreshSession;
import com.laptophub.laptophub_backend.auth.entity.RefreshToken;
import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.repository.RefreshSessionRepository;
import com.laptophub.laptophub_backend.auth.repository.RefreshTokenRepository;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;
import com.laptophub.laptophub_backend.enums.ErrorCode;
import com.laptophub.laptophub_backend.exception.UnauthorizedException;
import com.laptophub.laptophub_backend.security.jwt.JwtService;
import com.laptophub.laptophub_backend.security.principal.CustomUserDetails;
import com.laptophub.laptophub_backend.util.TokenUtils;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class RefreshRotationService {

    private final RefreshSessionRepository sessionRepository;

    private final RefreshTokenRepository tokenRepository;

    private final UserAccountRepository accountRepository;

    private final JwtService jwtService;

    public RefreshRotationService(
            RefreshSessionRepository sessionRepository,
            RefreshTokenRepository tokenRepository,
            UserAccountRepository accountRepository,
            JwtService jwtService
    ) {

        this.sessionRepository = sessionRepository;
        this.tokenRepository = tokenRepository;
        this.accountRepository = accountRepository;
        this.jwtService = jwtService;
    }

    @Transactional(
            noRollbackFor = UnauthorizedException.class
    )
    public RefreshTokenResponse refresh(
            RefreshTokenRequest request
    ) {

        String rawToken = request.refreshToken();

        if (!TokenUtils.isValidFormat(rawToken)) {

            throw invalidRefreshToken();
        }

        String tokenHash =
                TokenUtils.hashToken(rawToken);

        UUID sessionId = tokenRepository
                .findSessionIdByTokenHash(tokenHash)
                .orElseThrow(this::invalidRefreshToken);

        RefreshSession session = sessionRepository
                .findByIdForUpdate(sessionId)
                .orElseThrow(this::invalidRefreshToken);

        Instant now = Instant.now();

        if (!session.isActive(now)) {

            throw invalidRefreshToken();
        }

        RefreshToken currentToken = tokenRepository
                .findByTokenHash(tokenHash)
                .orElseThrow(this::invalidRefreshToken);

        if (!session.getId().equals(
                currentToken.getSessionId()
        )) {

            throw invalidRefreshToken();
        }

        // Detect token reuse

        if (currentToken.isUsed()) {

            session.revoke(now);

            sessionRepository.saveAndFlush(session);

            throw invalidRefreshToken();
        }

        UserAccount account = accountRepository
                .findById(session.getUserAccountId())
                .orElse(null);

        if (account == null
                || !account.isEnabled()
                || account.getCredentialVersion()
                != session.getCredentialVersion()) {

            session.revoke(now);

            sessionRepository.saveAndFlush(session);

            throw invalidRefreshToken();
        }

        currentToken.markUsed(now);

        tokenRepository.saveAndFlush(currentToken);

        String newRawToken =
                TokenUtils.generateToken();

        String newTokenHash =
                TokenUtils.hashToken(newRawToken);

        RefreshToken replacement =
                RefreshToken.create(
                        session.getId(),
                        newTokenHash
                );

        tokenRepository.saveAndFlush(replacement);

        CustomUserDetails principal =
                new CustomUserDetails(account);

        String accessToken;

        try {

            // Preserve the original session ID

            accessToken = jwtService.generateAccessToken(
                    principal,
                    session.getId()
            );

        } finally {

            principal.eraseCredentials();
        }

        return new RefreshTokenResponse(

                accessToken,

                newRawToken,

                "Bearer",

                jwtService.getAccessTokenExpirationSeconds(),

                session.getExpiresAt()
        );
    }

    private UnauthorizedException invalidRefreshToken() {

        return new UnauthorizedException(
                ErrorCode.INVALID_REFRESH_TOKEN,
                "Refresh token is invalid or expired"
        );
    }
}