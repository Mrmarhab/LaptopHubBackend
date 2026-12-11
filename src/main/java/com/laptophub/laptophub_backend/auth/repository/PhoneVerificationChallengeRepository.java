package com.laptophub.laptophub_backend.auth.repository;

import com.laptophub.laptophub_backend.auth.entity.PhoneVerificationChallenge;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface PhoneVerificationChallengeRepository
        extends JpaRepository<PhoneVerificationChallenge, UUID> {

    Optional<PhoneVerificationChallenge>
    findFirstByUserAccountIdOrderByIssuedAtDesc(
            UUID userAccountId
    );

    Optional<PhoneVerificationChallenge>
    findByUserAccountIdAndUsedAtIsNullAndRevokedAtIsNull(
            UUID userAccountId
    );

    long countByUserAccountIdAndIssuedAtAfter(
            UUID userAccountId,
            Instant issuedAt
    );
}