package com.laptophub.laptophub_backend.auth.service;

import com.laptophub.laptophub_backend.auth.entity.RefreshSession;
import com.laptophub.laptophub_backend.auth.entity.RefreshToken;
import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.repository.RefreshSessionRepository;
import com.laptophub.laptophub_backend.auth.repository.RefreshTokenRepository;
import com.laptophub.laptophub_backend.security.config.SecurityProperties;
import com.laptophub.laptophub_backend.util.TokenUtils;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class RefreshTokenService {

    private final RefreshSessionRepository sessionRepository;

    private final RefreshTokenRepository tokenRepository;

    private final SecurityProperties properties;

    public RefreshTokenService(
            RefreshSessionRepository sessionRepository,
            RefreshTokenRepository tokenRepository,
            SecurityProperties properties
    ) {

        this.sessionRepository = sessionRepository;
        this.tokenRepository = tokenRepository;
        this.properties = properties;
    }

    @Transactional(
            propagation = Propagation.MANDATORY
    )
    public IssuedRefreshToken createSession(
            UserAccount account
    ) {

        if (!account.isEnabled()) {

            throw new IllegalStateException(
                    "Cannot create session for disabled account"
            );
        }

        Instant expiresAt = Instant.now().plus(
                properties.refreshTokenExpiration()
        );

        RefreshSession session =
                RefreshSession.create(
                        account.getId(),
                        account.getCredentialVersion(),
                        expiresAt
                );

        sessionRepository.saveAndFlush(session);

        String rawToken =
                TokenUtils.generateToken();

        String tokenHash =
                TokenUtils.hashToken(rawToken);

        RefreshToken token =
                RefreshToken.create(
                        session.getId(),
                        tokenHash
                );

        tokenRepository.saveAndFlush(token);

        return new IssuedRefreshToken(
                rawToken,
                expiresAt,
                session.getId()
        );
    }

    public record IssuedRefreshToken(

            String token,

            Instant expiresAt,

            UUID sessionId

    ) {

        @Override
        public String toString() {

            return "IssuedRefreshToken[REDACTED]";
        }
    }
}