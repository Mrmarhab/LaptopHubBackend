package com.laptophub.laptophub_backend.auth.service;

import com.laptophub.laptophub_backend.auth.dto.request.EmailVerificationRequest;
import com.laptophub.laptophub_backend.auth.dto.response.EmailVerificationStatusResponse;
import com.laptophub.laptophub_backend.auth.entity.EmailVerificationToken;
import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.event.EmailVerificationEvent;
import com.laptophub.laptophub_backend.auth.repository.EmailVerificationTokenRepository;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;
import com.laptophub.laptophub_backend.enums.ErrorCode;
import com.laptophub.laptophub_backend.exception.BadRequestException;
import com.laptophub.laptophub_backend.exception.TooManyRequestsException;
import com.laptophub.laptophub_backend.exception.UnauthorizedException;
import com.laptophub.laptophub_backend.security.config.SecurityProperties;
import com.laptophub.laptophub_backend.util.TokenUtils;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class EmailVerificationService {

    private final UserAccountRepository accountRepository;

    private final EmailVerificationTokenRepository
            tokenRepository;

    private final SecurityProperties securityProperties;

    private final ApplicationEventPublisher eventPublisher;

    private final Duration resendCooldown;

    public EmailVerificationService(

            UserAccountRepository accountRepository,

            EmailVerificationTokenRepository tokenRepository,

            SecurityProperties securityProperties,

            ApplicationEventPublisher eventPublisher,

            @Value(
                    "${app.security.email-verification-resend-cooldown:60s}"
            )
            Duration resendCooldown

    ) {

        if (resendCooldown.isNegative()
                || resendCooldown.isZero()) {

            throw new IllegalArgumentException(
                    "Email verification cooldown must be positive"
            );
        }

        this.accountRepository = accountRepository;

        this.tokenRepository = tokenRepository;

        this.securityProperties = securityProperties;

        this.eventPublisher = eventPublisher;

        this.resendCooldown = resendCooldown;
    }

    // ================================================
    // REQUEST OR RESEND VERIFICATION EMAIL
    // ================================================

    @Transactional
    public void requestVerification(UUID accountId) {

        // 1. Lock authenticated account

        UserAccount account = accountRepository
                .findByIdForUpdate(accountId)
                .orElseThrow(this::invalidSession);

        if (!account.isEnabled()) {

            throw invalidSession();
        }

        // 2. Already verified: no email required

        if (account.isEmailVerified()) {

            return;
        }

        Instant now = Instant.now();

        // 3. Enforce resend cooldown

        tokenRepository
                .findFirstByUserAccountIdOrderByCreatedAtDesc(
                        accountId
                )
                .ifPresent(previousToken -> {

                    Instant allowedAt =
                            previousToken.getCreatedAt()
                                    .plus(resendCooldown);

                    if (now.isBefore(allowedAt)) {

                        throw new TooManyRequestsException(

                                ErrorCode
                                        .EMAIL_VERIFICATION_COOLDOWN,

                                "Please wait before requesting another verification email"
                        );
                    }
                });

        // 4. Revoke previous unused tokens

        List<EmailVerificationToken> previousTokens =
                tokenRepository
                        .findAllByUserAccountIdAndUsedAtIsNullAndRevokedAtIsNull(
                                accountId
                        );

        for (EmailVerificationToken previousToken
                : previousTokens) {

            previousToken.revoke(now);
        }

        tokenRepository.flush();

        // 5. Generate secure random token

        String rawToken =
                TokenUtils.generateToken();

        String tokenHash =
                TokenUtils.hashToken(rawToken);

        Instant expiresAt = now.plus(
                securityProperties
                        .emailVerificationExpiration()
        );

        // 6. Create verification record

        EmailVerificationToken token =
                EmailVerificationToken.create(

                        account.getId(),

                        account.getEmail(),

                        tokenHash,

                        account.getCredentialVersion(),

                        expiresAt
                );

        tokenRepository.saveAndFlush(token);

        // 7. Publish email event

        eventPublisher.publishEvent(
                new EmailVerificationEvent(

                        account.getEmail(),

                        rawToken,

                        expiresAt
                )
        );
    }

    // ================================================
    // VERIFY EMAIL
    // ================================================

    @Transactional
    public void verify(
            EmailVerificationRequest request
    ) {

        // 1. Validate raw token

        String rawToken = request.token();

        if (!TokenUtils.isValidFormat(rawToken)) {

            throw invalidToken();
        }

        String tokenHash =
                TokenUtils.hashToken(rawToken);

        // 2. Locate associated account

        UUID accountId = tokenRepository
                .findAccountIdByTokenHash(tokenHash)
                .orElseThrow(this::invalidToken);

        // 3. Lock account before reading token entity

        UserAccount account = accountRepository
                .findByIdForUpdate(accountId)
                .orElseThrow(this::invalidToken);

        // 4. Retrieve current verification token

        EmailVerificationToken token = tokenRepository
                .findByTokenHash(tokenHash)
                .orElseThrow(this::invalidToken);

        Instant now = Instant.now();

        // 5. Validate token state and account ownership

        if (!token.getUserAccountId().equals(
                account.getId()
        )) {

            throw invalidToken();
        }

        if (!token.isActive(now)) {

            throw invalidToken();
        }

        // 6. Validate account state

        if (!account.isEnabled()
                || account.isEmailVerified()) {

            throw invalidToken();
        }

        // 7. Ensure account email has not changed

        if (!account.getEmail().equals(
                token.getEmail()
        )) {

            throw invalidToken();
        }

        // 8. Validate account credential version

        if (account.getCredentialVersion()
                != token.getCredentialVersion()) {

            throw invalidToken();
        }

        // 9. Mark verification token as used

        token.markUsed(now);

        tokenRepository.saveAndFlush(token);

        // 10. Mark account email as verified

        account.markEmailVerified(now);

        accountRepository.saveAndFlush(account);

        // 11. Revoke any remaining unused tokens

        List<EmailVerificationToken> remainingTokens =
                tokenRepository
                        .findAllByUserAccountIdAndUsedAtIsNullAndRevokedAtIsNull(
                                accountId
                        );

        for (EmailVerificationToken remainingToken
                : remainingTokens) {

            remainingToken.revoke(now);
        }

        tokenRepository.flush();
    }

    // ================================================
    // GET EMAIL VERIFICATION STATUS
    // ================================================

    @Transactional(readOnly = true)
    public EmailVerificationStatusResponse getStatus(
            UUID accountId
    ) {

        UserAccount account = accountRepository
                .findById(accountId)
                .orElseThrow(this::invalidSession);

        if (!account.isEnabled()) {

            throw invalidSession();
        }

        return new EmailVerificationStatusResponse(

                account.getEmail(),

                account.isEmailVerified(),

                account.getEmailVerifiedAt()
        );
    }

    // ================================================
    // EXCEPTION HELPERS
    // ================================================

    private BadRequestException invalidToken() {

        return new BadRequestException(

                ErrorCode.INVALID_EMAIL_VERIFICATION_TOKEN,

                "Email verification token is invalid or expired"
        );
    }

    private UnauthorizedException invalidSession() {

        return new UnauthorizedException(

                ErrorCode.INVALID_SESSION,

                "Authentication session is invalid"
        );
    }
}