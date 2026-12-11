package com.laptophub.laptophub_backend.auth.service;

import com.laptophub.laptophub_backend.auth.dto.request.PhoneVerificationRequest;
import com.laptophub.laptophub_backend.auth.dto.response.PhoneVerificationStatusResponse;
import com.laptophub.laptophub_backend.auth.entity.PhoneVerificationChallenge;
import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.event.PhoneOtpEvent;
import com.laptophub.laptophub_backend.auth.repository.PhoneVerificationChallengeRepository;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;

import com.laptophub.laptophub_backend.enums.ErrorCode;
import com.laptophub.laptophub_backend.exception.BadRequestException;
import com.laptophub.laptophub_backend.exception.InvalidPhoneOtpException;
import com.laptophub.laptophub_backend.exception.TooManyRequestsException;
import com.laptophub.laptophub_backend.exception.UnauthorizedException;

import com.laptophub.laptophub_backend.security.config.SecurityProperties;
import com.laptophub.laptophub_backend.security.service.OtpService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class PhoneVerificationService {

    private final UserAccountRepository accountRepository;

    private final PhoneVerificationChallengeRepository
            challengeRepository;

    private final SecurityProperties securityProperties;

    private final OtpService otpService;

    private final ApplicationEventPublisher eventPublisher;

    private final int hourlyLimit;

    public PhoneVerificationService(

            UserAccountRepository accountRepository,

            PhoneVerificationChallengeRepository
                    challengeRepository,

            SecurityProperties securityProperties,

            OtpService otpService,

            ApplicationEventPublisher eventPublisher,

            @Value(
                    "${app.security.phone-otp-hourly-limit:5}"
            )
            int hourlyLimit

    ) {

        if (hourlyLimit < 1) {

            throw new IllegalArgumentException(
                    "OTP hourly limit must be positive"
            );
        }

        if (securityProperties.otpLength() != 6) {

            throw new IllegalArgumentException(
                    "Phone verification requires six-digit OTP codes"
            );
        }

        this.accountRepository = accountRepository;

        this.challengeRepository = challengeRepository;

        this.securityProperties = securityProperties;

        this.otpService = otpService;

        this.eventPublisher = eventPublisher;

        this.hourlyLimit = hourlyLimit;
    }

    // ================================================
    // REQUEST OR RESEND OTP
    // ================================================

    @Transactional
    public void requestOtp(UUID accountId) {

        // 1. Lock authenticated account

        UserAccount account = accountRepository
                .findByIdForUpdate(accountId)
                .orElseThrow(this::invalidSession);

        if (!account.isEnabled()) {

            throw invalidSession();
        }

        // 2. Already verified: no OTP required

        if (account.isPhoneVerified()) {

            return;
        }

        // 3. Validate registered phone number

        String phoneNumber =
                account.getPhoneNumber();

        if (phoneNumber == null
                || phoneNumber.isBlank()) {

            throw new BadRequestException(

                    ErrorCode.PHONE_NUMBER_REQUIRED,

                    "Account does not have a phone number"
            );
        }

        if (!phoneNumber.matches(
                "^[+]947[0-9]{8}$"
        )) {

            throw new BadRequestException(

                    ErrorCode.INVALID_PHONE_NUMBER,

                    "Account phone number is invalid"
            );
        }

        Instant now = Instant.now();

        // 4. Enforce resend cooldown

        Optional<PhoneVerificationChallenge>
                latestChallenge = challengeRepository
                .findFirstByUserAccountIdOrderByIssuedAtDesc(
                        accountId
                );

        latestChallenge.ifPresent(previous -> {

            Instant allowedAt =
                    previous.getIssuedAt().plus(
                            securityProperties
                                    .otpResendCooldown()
                    );

            if (now.isBefore(allowedAt)) {

                throw new TooManyRequestsException(

                        ErrorCode.PHONE_OTP_COOLDOWN,

                        "Please wait before requesting another OTP"
                );
            }
        });

        // 5. Enforce rolling hourly request limit

        long recentRequests = challengeRepository
                .countByUserAccountIdAndIssuedAtAfter(

                        accountId,

                        now.minus(Duration.ofHours(1))
                );

        if (recentRequests >= hourlyLimit) {

            throw new TooManyRequestsException(

                    ErrorCode.PHONE_OTP_RATE_LIMIT,

                    "Hourly OTP request limit reached"
            );
        }

        // 6. Revoke any previous open challenge

        challengeRepository
                .findByUserAccountIdAndUsedAtIsNullAndRevokedAtIsNull(
                        accountId
                )
                .ifPresent(previous ->
                        previous.revoke(now)
                );

        // Flush before inserting the replacement

        challengeRepository.flush();

        // 7. Generate secure OTP and challenge ID

        UUID challengeId =
                UUID.randomUUID();

        String rawOtp =
                otpService.generateOtp();

        String otpHash =
                otpService.hashOtp(
                        challengeId,
                        rawOtp
                );

        // 8. Calculate expiration time

        Instant expiresAt =
                now.plus(
                        securityProperties
                                .otpExpiration()
                );

        // 9. Create protected challenge

        PhoneVerificationChallenge challenge =
                PhoneVerificationChallenge.create(

                        challengeId,

                        account.getId(),

                        phoneNumber,

                        otpHash,

                        account.getCredentialVersion(),

                        now,

                        expiresAt
                );

        challengeRepository.saveAndFlush(
                challenge
        );

        // 10. Publish OTP delivery event

        eventPublisher.publishEvent(

                new PhoneOtpEvent(

                        phoneNumber,

                        rawOtp
                )
        );
    }

    // ================================================
    // VERIFY PHONE OTP
    // ================================================

    @Transactional(
            noRollbackFor = InvalidPhoneOtpException.class
    )
    public void verify(
            UUID accountId,
            PhoneVerificationRequest request
    ) {

        // 1. Validate OTP format

        if (request == null
                || !otpService.isValidFormat(
                request.otp()
        )) {

            throw invalidOtp();
        }

        // 2. Lock authenticated account

        UserAccount account = accountRepository
                .findByIdForUpdate(accountId)
                .orElseThrow(this::invalidSession);

        if (!account.isEnabled()) {

            throw invalidSession();
        }

        if (account.isPhoneVerified()) {

            throw invalidOtp();
        }

        // 3. Get the latest challenge

        PhoneVerificationChallenge challenge =
                challengeRepository
                        .findFirstByUserAccountIdOrderByIssuedAtDesc(
                                accountId
                        )
                        .orElseThrow(this::invalidOtp);

        Instant now = Instant.now();

        int maxAttempts =
                securityProperties.otpMaxAttempts();

        // 4. Validate account ownership

        if (!challenge.getUserAccountId().equals(
                account.getId()
        )) {

            throw invalidOtp();
        }

        // 5. Validate challenge state and remaining attempts

        if (!challenge.isActive(now, maxAttempts)) {

            throw invalidOtp();
        }

        // 6. Ensure registered phone number has not changed

        if (account.getPhoneNumber() == null
                || !account.getPhoneNumber().equals(
                challenge.getPhoneNumber()
        )) {

            challenge.revoke(now);

            challengeRepository.saveAndFlush(
                    challenge
            );

            throw invalidOtp();
        }

        // 7. Validate account credential version

        if (account.getCredentialVersion()
                != challenge.getCredentialVersion()) {

            challenge.revoke(now);

            challengeRepository.saveAndFlush(
                    challenge
            );

            throw invalidOtp();
        }

        // 8. Compare submitted OTP with stored digest

        String submittedHash =
                otpService.hashOtp(
                        challenge.getId(),
                        request.otp()
                );

        boolean validOtp =
                MessageDigest.isEqual(

                        submittedHash.getBytes(
                                StandardCharsets.UTF_8
                        ),

                        challenge.getOtpHash().getBytes(
                                StandardCharsets.UTF_8
                        )
                );

        // 9. Handle incorrect OTP

        if (!validOtp) {

            challenge.recordFailedAttempt(
                    now,
                    maxAttempts
            );

            challengeRepository.saveAndFlush(
                    challenge
            );

            throw invalidOtp();
        }

        // 10. Mark challenge as used

        challenge.markUsed(
                now,
                maxAttempts
        );

        challengeRepository.saveAndFlush(
                challenge
        );

        // 11. Mark account phone number as verified

        account.markPhoneVerified(now);

        accountRepository.saveAndFlush(
                account
        );
    }

    // ================================================
    // GET PHONE VERIFICATION STATUS
    // ================================================

    @Transactional(readOnly = true)
    public PhoneVerificationStatusResponse getStatus(
            UUID accountId
    ) {

        UserAccount account = accountRepository
                .findById(accountId)
                .orElseThrow(this::invalidSession);

        if (!account.isEnabled()) {

            throw invalidSession();
        }

        return new PhoneVerificationStatusResponse(

                account.getPhoneNumber(),

                account.isPhoneVerified(),

                account.getPhoneVerifiedAt()
        );
    }

    // ================================================
    // EXCEPTION HELPERS
    // ================================================

    private InvalidPhoneOtpException invalidOtp() {

        return new InvalidPhoneOtpException(
                "Phone verification OTP is invalid or expired"
        );
    }

    private UnauthorizedException invalidSession() {

        return new UnauthorizedException(

                ErrorCode.INVALID_SESSION,

                "Authentication session is invalid"
        );
    }
}