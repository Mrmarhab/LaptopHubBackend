package com.laptophub.laptophub_backend.auth.service;

import com.laptophub.laptophub_backend.auth.dto.request.ForgotPasswordRequest;
import com.laptophub.laptophub_backend.auth.dto.request.ResetPasswordRequest;
import com.laptophub.laptophub_backend.auth.entity.PasswordResetToken;
import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.enums.Role;
import com.laptophub.laptophub_backend.auth.event.PasswordResetEvent;
import com.laptophub.laptophub_backend.auth.repository.PasswordResetTokenRepository;
import com.laptophub.laptophub_backend.auth.repository.RefreshSessionRepository;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;

import com.laptophub.laptophub_backend.enums.ErrorCode;
import com.laptophub.laptophub_backend.exception.BadRequestException;

import com.laptophub.laptophub_backend.security.config.SecurityProperties;
import com.laptophub.laptophub_backend.security.service.PasswordService;
import com.laptophub.laptophub_backend.util.TokenUtils;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class PasswordResetService {

    private final UserAccountRepository
            accountRepository;

    private final PasswordResetTokenRepository
            tokenRepository;

    private final RefreshSessionRepository
            sessionRepository;

    private final PasswordService
            passwordService;

    private final SecurityProperties
            securityProperties;

    private final ApplicationEventPublisher
            eventPublisher;

    private static final long RESEND_COOLDOWN_SECONDS = 60;

    // ================================================
    // CONSTRUCTOR
    // ================================================

    public PasswordResetService(

            UserAccountRepository accountRepository,

            PasswordResetTokenRepository tokenRepository,

            RefreshSessionRepository sessionRepository,

            PasswordService passwordService,

            SecurityProperties securityProperties,

            ApplicationEventPublisher eventPublisher

    ) {

        this.accountRepository = accountRepository;

        this.tokenRepository = tokenRepository;

        this.sessionRepository = sessionRepository;

        this.passwordService = passwordService;

        this.securityProperties = securityProperties;

        this.eventPublisher = eventPublisher;
    }

    // ================================================
    // FORGOT PASSWORD
    // ================================================

    @Transactional
    public void forgotPassword(
            ForgotPasswordRequest request
    ) {

        // 1. Normalize email address

        String email = request.email()
                .strip()
                .toLowerCase(Locale.ROOT);

        // 2. Find registered account

        UserAccount foundAccount = accountRepository
                .findByEmail(email)
                .orElse(null);

        // Do not reveal whether the account exists.

        if (foundAccount == null) {

            return;
        }

        // 3. Lock account to prevent concurrent operations

        UserAccount account = accountRepository
                .findByIdForUpdate(
                        foundAccount.getId()
                )
                .orElse(null);

        // 4. Validate account eligibility

        if (account == null
                || !account.isEnabled()
                || !account.isEmailVerified()
                || !email.equals(account.getEmail())
                || account.getRole() != Role.CUSTOMER) {

            return;
        }

        Instant now = Instant.now();

        // 5. Check previous password reset request

        PasswordResetToken previousToken =
                tokenRepository
                        .findFirstByUserAccountIdOrderByIssuedAtDesc(
                                account.getId()
                        )
                        .orElse(null);

        // 6. Enforce resend cooldown

        if (previousToken != null
                && now.isBefore(
                previousToken.getIssuedAt().plusSeconds(
                        RESEND_COOLDOWN_SECONDS
                )
        )) {

            // Return the same generic success response.

            return;
        }

        // 7. Revoke existing unused reset token

        tokenRepository
                .findByUserAccountIdAndUsedAtIsNullAndRevokedAtIsNull(
                        account.getId()
                )
                .ifPresent(previous ->
                        previous.revoke(now)
                );

        // Flush before inserting replacement token.

        tokenRepository.flush();

        // 8. Generate secure random reset token

        String rawToken =
                TokenUtils.generateToken();

        // 9. Hash reset token before storing

        String tokenHash =
                TokenUtils.hashToken(rawToken);

        // 10. Calculate token expiration

        Instant expiresAt = now.plus(
                securityProperties
                        .passwordResetExpiration()
        );

        // 11. Create password reset token entity

        PasswordResetToken resetToken =
                PasswordResetToken.create(

                        account.getId(),

                        account.getEmail(),

                        tokenHash,

                        account.getCredentialVersion(),

                        now,

                        expiresAt
                );

        // 12. Save protected reset token

        tokenRepository.saveAndFlush(
                resetToken
        );

        // 13. Publish password reset email event

        eventPublisher.publishEvent(

                new PasswordResetEvent(

                        account.getEmail(),

                        rawToken,

                        expiresAt
                )
        );
    }

    // ================================================
    // RESET PASSWORD
    // ================================================

    @Transactional
    public void resetPassword(
            ResetPasswordRequest request
    ) {

        // 1. Validate reset token format

        if (request == null
                || !TokenUtils.isValidFormat(
                request.token()
        )) {

            throw invalidToken();
        }

        // 2. Validate new password confirmation

        if (request.newPassword() == null
                || !request.newPassword().equals(
                request.confirmPassword()
        )) {

            throw new BadRequestException(

                    ErrorCode.PASSWORD_MISMATCH,

                    "Passwords do not match"
            );
        }

        // 3. Validate password security policy

        passwordService.validatePassword(
                request.newPassword()
        );

        // 4. Hash submitted reset token

        String tokenHash =
                TokenUtils.hashToken(
                        request.token()
                );

        // 5. Find associated account ID

        UUID accountId = tokenRepository
                .findAccountIdByTokenHash(
                        tokenHash
                )
                .orElseThrow(this::invalidToken);

        // 6. Lock associated account

        UserAccount account = accountRepository
                .findByIdForUpdate(
                        accountId
                )
                .orElseThrow(this::invalidToken);

        // 7. Retrieve current reset token

        PasswordResetToken resetToken =
                tokenRepository
                        .findByTokenHash(tokenHash)
                        .orElseThrow(this::invalidToken);

        Instant now = Instant.now();

        // 8. Validate reset token state

        if (!resetToken.isActive(now)) {

            throw invalidToken();
        }

        // 9. Validate account status

        if (!account.isEnabled()
                || !account.isEmailVerified()
                || account.getRole() != Role.CUSTOMER) {

            throw invalidToken();
        }

        // 10. Validate account ownership

        if (!account.getId().equals(
                resetToken.getUserAccountId()
        )) {

            throw invalidToken();
        }

        // 11. Ensure registered email has not changed

        if (!account.getEmail().equals(
                resetToken.getEmail()
        )) {

            throw invalidToken();
        }

        // 12. Validate account credential version

        if (account.getCredentialVersion()
                != resetToken.getCredentialVersion()) {

            throw invalidToken();
        }

        // 13. Hash new password using BCrypt

        String newPasswordHash =
                passwordService.encodePassword(
                        request.newPassword()
                );

        // 14. Mark reset token as used

        resetToken.markUsed(now);

        tokenRepository.saveAndFlush(
                resetToken
        );

        // 15. Update account password
        // This also increments credential version.

        account.changePassword(
                newPasswordHash
        );

        accountRepository.saveAndFlush(
                account
        );

        // 16. Revoke all existing authentication sessions

        sessionRepository.revokeAllSessions(

                accountId,

                Instant.now()
        );
    }

    // ================================================
    // EXCEPTION HELPER
    // ================================================

    private BadRequestException invalidToken() {

        return new BadRequestException(

                ErrorCode.INVALID_PASSWORD_RESET_TOKEN,

                "Password reset token is invalid or expired"
        );
    }
}