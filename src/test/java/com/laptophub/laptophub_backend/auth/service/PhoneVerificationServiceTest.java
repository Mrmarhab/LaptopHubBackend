package com.laptophub.laptophub_backend.auth.service;

import com.laptophub.laptophub_backend.auth.dto.request.PhoneVerificationRequest;
import com.laptophub.laptophub_backend.auth.dto.response.PhoneVerificationStatusResponse;
import com.laptophub.laptophub_backend.auth.entity.PhoneVerificationChallenge;
import com.laptophub.laptophub_backend.auth.entity.UserAccount;
import com.laptophub.laptophub_backend.auth.event.PhoneOtpEvent;
import com.laptophub.laptophub_backend.auth.repository.PhoneVerificationChallengeRepository;
import com.laptophub.laptophub_backend.auth.repository.UserAccountRepository;

import com.laptophub.laptophub_backend.exception.BadRequestException;
import com.laptophub.laptophub_backend.exception.InvalidPhoneOtpException;
import com.laptophub.laptophub_backend.exception.TooManyRequestsException;
import com.laptophub.laptophub_backend.exception.UnauthorizedException;

import com.laptophub.laptophub_backend.security.config.SecurityProperties;
import com.laptophub.laptophub_backend.security.service.OtpService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.context.ApplicationEventPublisher;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PhoneVerificationServiceTest {

    @Mock
    private UserAccountRepository accountRepository;

    @Mock
    private PhoneVerificationChallengeRepository
            challengeRepository;

    @Mock
    private SecurityProperties securityProperties;

    @Mock
    private OtpService otpService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private UserAccount account;

    private PhoneVerificationService service;

    private UUID accountId;

    private static final String PHONE_NUMBER =
            "+94771234567";

    private static final String CORRECT_OTP =
            "123456";

    private static final String WRONG_OTP =
            "654321";

    private static final String CORRECT_HASH =
            "a".repeat(64);

    private static final String WRONG_HASH =
            "b".repeat(64);

    private static final int MAX_ATTEMPTS = 5;

    @BeforeEach
    void setUp() {

        accountId = UUID.randomUUID();

        when(securityProperties.otpLength())
                .thenReturn(6);

        service = new PhoneVerificationService(
                accountRepository,
                challengeRepository,
                securityProperties,
                otpService,
                eventPublisher,
                5
        );
    }

    // ================================================
    // HELPER METHODS
    // ================================================

    private void mockEnabledAccount() {

        when(accountRepository.findByIdForUpdate(
                accountId
        )).thenReturn(Optional.of(account));

        when(account.isEnabled())
                .thenReturn(true);
    }

    private PhoneVerificationChallenge createChallenge(
            Instant issuedAt,
            Instant expiresAt
    ) {

        return PhoneVerificationChallenge.create(
                UUID.randomUUID(),
                accountId,
                PHONE_NUMBER,
                CORRECT_HASH,
                0L,
                issuedAt,
                expiresAt
        );
    }

    private PhoneVerificationChallenge activeChallenge() {

        Instant now = Instant.now();

        return createChallenge(
                now.minusSeconds(10),
                now.plusSeconds(290)
        );
    }

    private void mockVerification(
            PhoneVerificationChallenge challenge,
            String otp
    ) {

        when(otpService.isValidFormat(otp))
                .thenReturn(true);

        mockEnabledAccount();

        when(account.getId())
                .thenReturn(accountId);

        when(challengeRepository
                .findFirstByUserAccountIdOrderByIssuedAtDesc(
                        accountId
                ))
                .thenReturn(Optional.of(challenge));

        when(securityProperties.otpMaxAttempts())
                .thenReturn(MAX_ATTEMPTS);
    }

    private void mockRequestAccount() {

        mockEnabledAccount();

        when(account.getPhoneNumber())
                .thenReturn(PHONE_NUMBER);
    }

    private void mockSuccessfulIssuance() {

        when(account.getId())
                .thenReturn(accountId);

        when(securityProperties.otpExpiration())
                .thenReturn(Duration.ofMinutes(5));

        when(otpService.generateOtp())
                .thenReturn(CORRECT_OTP);

        when(otpService.hashOtp(
                any(UUID.class),
                eq(CORRECT_OTP)
        )).thenReturn(CORRECT_HASH);
    }

    // ================================================
    // REQUEST OTP TESTS
    // ================================================

    @Test
    void shouldRequestOtpSuccessfully() {

        mockRequestAccount();

        mockSuccessfulIssuance();

        service.requestOtp(accountId);

        ArgumentCaptor<PhoneVerificationChallenge>
                captor = ArgumentCaptor.forClass(
                PhoneVerificationChallenge.class
        );

        verify(challengeRepository)
                .saveAndFlush(captor.capture());

        PhoneVerificationChallenge saved =
                captor.getValue();

        assertEquals(
                accountId,
                saved.getUserAccountId()
        );

        assertEquals(
                PHONE_NUMBER,
                saved.getPhoneNumber()
        );

        assertEquals(
                CORRECT_HASH,
                saved.getOtpHash()
        );

        assertNotEquals(
                CORRECT_OTP,
                saved.getOtpHash()
        );

        assertEquals(
                Duration.ofMinutes(5),
                Duration.between(
                        saved.getIssuedAt(),
                        saved.getExpiresAt()
                )
        );

        assertEquals(
                0,
                saved.getFailedAttempts()
        );

        assertNull(saved.getUsedAt());

        assertNull(saved.getRevokedAt());

        verify(eventPublisher)
                .publishEvent(any(PhoneOtpEvent.class));
    }

    @Test
    void shouldRejectMissingAccountWhenRequestingOtp() {

        when(accountRepository.findByIdForUpdate(
                accountId
        )).thenReturn(Optional.empty());

        assertThrows(
                UnauthorizedException.class,
                () -> service.requestOtp(accountId)
        );

        verifyNoInteractions(
                challengeRepository,
                eventPublisher
        );
    }

    @Test
    void shouldRejectDisabledAccount() {

        when(accountRepository.findByIdForUpdate(
                accountId
        )).thenReturn(Optional.of(account));

        when(account.isEnabled())
                .thenReturn(false);

        assertThrows(
                UnauthorizedException.class,
                () -> service.requestOtp(accountId)
        );

        verifyNoInteractions(
                challengeRepository,
                eventPublisher
        );
    }

    @Test
    void shouldNotSendOtpForVerifiedAccount() {

        mockEnabledAccount();

        when(account.isPhoneVerified())
                .thenReturn(true);

        service.requestOtp(accountId);

        verifyNoInteractions(
                challengeRepository,
                otpService,
                eventPublisher
        );
    }

    @Test
    void shouldRejectMissingPhoneNumber() {

        mockEnabledAccount();

        when(account.getPhoneNumber())
                .thenReturn(null);

        assertThrows(
                BadRequestException.class,
                () -> service.requestOtp(accountId)
        );

        verifyNoInteractions(
                challengeRepository,
                eventPublisher
        );
    }

    @Test
    void shouldRejectInvalidPhoneNumber() {

        mockEnabledAccount();

        when(account.getPhoneNumber())
                .thenReturn("123456");

        assertThrows(
                BadRequestException.class,
                () -> service.requestOtp(accountId)
        );

        verifyNoInteractions(
                challengeRepository,
                eventPublisher
        );
    }

    @Test
    void shouldEnforceResendCooldown() {

        mockRequestAccount();

        PhoneVerificationChallenge previous =
                activeChallenge();

        when(challengeRepository
                .findFirstByUserAccountIdOrderByIssuedAtDesc(
                        accountId
                ))
                .thenReturn(Optional.of(previous));

        when(securityProperties.otpResendCooldown())
                .thenReturn(Duration.ofSeconds(60));

        assertThrows(
                TooManyRequestsException.class,
                () -> service.requestOtp(accountId)
        );

        verify(challengeRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void shouldEnforceHourlyRequestLimit() {

        mockRequestAccount();

        when(challengeRepository
                .countByUserAccountIdAndIssuedAtAfter(
                        eq(accountId),
                        any(Instant.class)
                ))
                .thenReturn(5L);

        assertThrows(
                TooManyRequestsException.class,
                () -> service.requestOtp(accountId)
        );

        verify(challengeRepository, never())
                .saveAndFlush(any());

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void shouldRevokePreviousChallengeWhenResending() {

        mockRequestAccount();

        mockSuccessfulIssuance();

        Instant now = Instant.now();

        PhoneVerificationChallenge previous =
                createChallenge(
                        now.minusSeconds(120),
                        now.plusSeconds(180)
                );

        when(challengeRepository
                .findFirstByUserAccountIdOrderByIssuedAtDesc(
                        accountId
                ))
                .thenReturn(Optional.of(previous));

        when(securityProperties.otpResendCooldown())
                .thenReturn(Duration.ofSeconds(60));

        when(challengeRepository
                .findByUserAccountIdAndUsedAtIsNullAndRevokedAtIsNull(
                        accountId
                ))
                .thenReturn(Optional.of(previous));

        service.requestOtp(accountId);

        assertTrue(previous.isRevoked());

        assertNotNull(previous.getRevokedAt());

        verify(challengeRepository).flush();

        verify(challengeRepository)
                .saveAndFlush(
                        any(PhoneVerificationChallenge.class)
                );

        verify(eventPublisher)
                .publishEvent(any(PhoneOtpEvent.class));
    }

    // ================================================
    // VERIFY OTP TESTS
    // ================================================

    @Test
    void shouldVerifyCorrectOtpSuccessfully() {

        PhoneVerificationChallenge challenge =
                activeChallenge();

        mockVerification(
                challenge,
                CORRECT_OTP
        );

        when(account.getPhoneNumber())
                .thenReturn(PHONE_NUMBER);

        when(otpService.hashOtp(
                challenge.getId(),
                CORRECT_OTP
        )).thenReturn(CORRECT_HASH);

        service.verify(
                accountId,
                new PhoneVerificationRequest(CORRECT_OTP)
        );

        assertTrue(challenge.isUsed());

        assertNotNull(challenge.getUsedAt());

        verify(account)
                .markPhoneVerified(any(Instant.class));

        verify(accountRepository)
                .saveAndFlush(account);

        verify(challengeRepository)
                .saveAndFlush(challenge);
    }

    @Test
    void shouldRejectMalformedOtp() {

        when(otpService.isValidFormat("123"))
                .thenReturn(false);

        assertThrows(
                InvalidPhoneOtpException.class,
                () -> service.verify(
                        accountId,
                        new PhoneVerificationRequest("123")
                )
        );

        verifyNoInteractions(
                accountRepository,
                challengeRepository
        );
    }

    @Test
    void shouldRejectNullRequest() {

        assertThrows(
                InvalidPhoneOtpException.class,
                () -> service.verify(accountId, null)
        );

        verifyNoInteractions(
                accountRepository,
                challengeRepository
        );
    }

    @Test
    void shouldRejectMissingChallenge() {

        when(otpService.isValidFormat(CORRECT_OTP))
                .thenReturn(true);

        mockEnabledAccount();

        when(challengeRepository
                .findFirstByUserAccountIdOrderByIssuedAtDesc(
                        accountId
                ))
                .thenReturn(Optional.empty());

        assertThrows(
                InvalidPhoneOtpException.class,
                () -> service.verify(
                        accountId,
                        new PhoneVerificationRequest(CORRECT_OTP)
                )
        );
    }

    @Test
    void shouldRejectIncorrectOtpAndIncrementAttempts() {

        PhoneVerificationChallenge challenge =
                activeChallenge();

        mockVerification(
                challenge,
                WRONG_OTP
        );

        when(account.getPhoneNumber())
                .thenReturn(PHONE_NUMBER);

        when(otpService.hashOtp(
                challenge.getId(),
                WRONG_OTP
        )).thenReturn(WRONG_HASH);

        assertThrows(
                InvalidPhoneOtpException.class,
                () -> service.verify(
                        accountId,
                        new PhoneVerificationRequest(WRONG_OTP)
                )
        );

        assertEquals(
                1,
                challenge.getFailedAttempts()
        );

        assertFalse(challenge.isUsed());

        verify(challengeRepository)
                .saveAndFlush(challenge);

        verify(account, never())
                .markPhoneVerified(any());
    }

    @Test
    void shouldRevokeChallengeAfterFifthIncorrectOtp() {

        PhoneVerificationChallenge challenge =
                activeChallenge();

        Instant now = Instant.now();

        for (int i = 0; i < 4; i++) {

            challenge.recordFailedAttempt(
                    now,
                    MAX_ATTEMPTS
            );
        }

        mockVerification(
                challenge,
                WRONG_OTP
        );

        when(account.getPhoneNumber())
                .thenReturn(PHONE_NUMBER);

        when(otpService.hashOtp(
                challenge.getId(),
                WRONG_OTP
        )).thenReturn(WRONG_HASH);

        assertThrows(
                InvalidPhoneOtpException.class,
                () -> service.verify(
                        accountId,
                        new PhoneVerificationRequest(WRONG_OTP)
                )
        );

        assertEquals(
                5,
                challenge.getFailedAttempts()
        );

        assertTrue(challenge.isRevoked());

        verify(challengeRepository)
                .saveAndFlush(challenge);

        verify(account, never())
                .markPhoneVerified(any());
    }

    @Test
    void shouldRejectExpiredOtp() {

        Instant now = Instant.now();

        PhoneVerificationChallenge challenge =
                createChallenge(
                        now.minusSeconds(600),
                        now.minusSeconds(300)
                );

        mockVerification(
                challenge,
                CORRECT_OTP
        );

        assertThrows(
                InvalidPhoneOtpException.class,
                () -> service.verify(
                        accountId,
                        new PhoneVerificationRequest(CORRECT_OTP)
                )
        );

        verify(otpService, never())
                .hashOtp(any(UUID.class), anyString());

        verify(account, never())
                .markPhoneVerified(any());
    }

    @Test
    void shouldRejectUsedOtp() {

        PhoneVerificationChallenge challenge =
                activeChallenge();

        challenge.markUsed(
                Instant.now(),
                MAX_ATTEMPTS
        );

        mockVerification(
                challenge,
                CORRECT_OTP
        );

        assertThrows(
                InvalidPhoneOtpException.class,
                () -> service.verify(
                        accountId,
                        new PhoneVerificationRequest(CORRECT_OTP)
                )
        );

        verify(account, never())
                .markPhoneVerified(any());
    }

    @Test
    void shouldRejectRevokedOtp() {

        PhoneVerificationChallenge challenge =
                activeChallenge();

        challenge.revoke(Instant.now());

        mockVerification(
                challenge,
                CORRECT_OTP
        );

        assertThrows(
                InvalidPhoneOtpException.class,
                () -> service.verify(
                        accountId,
                        new PhoneVerificationRequest(CORRECT_OTP)
                )
        );

        verify(account, never())
                .markPhoneVerified(any());
    }

    @Test
    void shouldRevokeOtpWhenPhoneNumberChanged() {

        PhoneVerificationChallenge challenge =
                activeChallenge();

        mockVerification(
                challenge,
                CORRECT_OTP
        );

        when(account.getPhoneNumber())
                .thenReturn("+94712345678");

        assertThrows(
                InvalidPhoneOtpException.class,
                () -> service.verify(
                        accountId,
                        new PhoneVerificationRequest(CORRECT_OTP)
                )
        );

        assertTrue(challenge.isRevoked());

        verify(challengeRepository)
                .saveAndFlush(challenge);

        verify(account, never())
                .markPhoneVerified(any());
    }

    @Test
    void shouldRevokeOtpWhenCredentialVersionChanged() {

        PhoneVerificationChallenge challenge =
                activeChallenge();

        mockVerification(
                challenge,
                CORRECT_OTP
        );

        when(account.getPhoneNumber())
                .thenReturn(PHONE_NUMBER);

        when(account.getCredentialVersion())
                .thenReturn(1L);

        assertThrows(
                InvalidPhoneOtpException.class,
                () -> service.verify(
                        accountId,
                        new PhoneVerificationRequest(CORRECT_OTP)
                )
        );

        assertTrue(challenge.isRevoked());

        verify(challengeRepository)
                .saveAndFlush(challenge);
    }

    @Test
    void shouldRejectChallengeBelongingToAnotherAccount() {

        Instant now = Instant.now();

        PhoneVerificationChallenge challenge =
                PhoneVerificationChallenge.create(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        PHONE_NUMBER,
                        CORRECT_HASH,
                        0L,
                        now.minusSeconds(10),
                        now.plusSeconds(290)
                );

        mockVerification(
                challenge,
                CORRECT_OTP
        );

        assertThrows(
                InvalidPhoneOtpException.class,
                () -> service.verify(
                        accountId,
                        new PhoneVerificationRequest(CORRECT_OTP)
                )
        );

        verify(account, never())
                .markPhoneVerified(any());
    }

    // ================================================
    // STATUS TESTS
    // ================================================

    @Test
    void shouldReturnUnverifiedPhoneStatus() {

        when(accountRepository.findById(accountId))
                .thenReturn(Optional.of(account));

        when(account.isEnabled())
                .thenReturn(true);

        when(account.getPhoneNumber())
                .thenReturn(PHONE_NUMBER);

        PhoneVerificationStatusResponse response =
                service.getStatus(accountId);

        assertEquals(
                PHONE_NUMBER,
                response.phoneNumber()
        );

        assertFalse(response.phoneVerified());

        assertNull(response.phoneVerifiedAt());
    }

    @Test
    void shouldReturnVerifiedPhoneStatus() {

        Instant verifiedAt = Instant.now();

        when(accountRepository.findById(accountId))
                .thenReturn(Optional.of(account));

        when(account.isEnabled())
                .thenReturn(true);

        when(account.getPhoneNumber())
                .thenReturn(PHONE_NUMBER);

        when(account.isPhoneVerified())
                .thenReturn(true);

        when(account.getPhoneVerifiedAt())
                .thenReturn(verifiedAt);

        PhoneVerificationStatusResponse response =
                service.getStatus(accountId);

        assertEquals(
                PHONE_NUMBER,
                response.phoneNumber()
        );

        assertTrue(response.phoneVerified());

        assertEquals(
                verifiedAt,
                response.phoneVerifiedAt()
        );
    }
}