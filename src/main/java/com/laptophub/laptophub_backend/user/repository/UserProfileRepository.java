package com.laptophub.laptophub_backend.user.repository;

import com.laptophub.laptophub_backend.user.entity.UserProfile;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UserProfileRepository
        extends JpaRepository<UserProfile, UUID> {

    Optional<UserProfile> findByUserAccountId(
            UUID userAccountId
    );

    boolean existsByUserAccountId(
            UUID userAccountId
    );

    Optional<UserProfile> findByIdAndUserAccountId(
            UUID id,
            UUID userAccountId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT profile
            FROM UserProfile profile
            WHERE profile.userAccountId = :userAccountId
            """)
    Optional<UserProfile> findByUserAccountIdForUpdate(
            @Param("userAccountId") UUID userAccountId
    );
}