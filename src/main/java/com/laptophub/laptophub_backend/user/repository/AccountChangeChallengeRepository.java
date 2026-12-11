package com.laptophub.laptophub_backend.user.repository;

import com.laptophub.laptophub_backend.user.entity.AccountChangeChallenge;
import com.laptophub.laptophub_backend.user.enums.AccountChangeType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
import java.time.Instant;
public interface AccountChangeChallengeRepository extends JpaRepository<AccountChangeChallenge,UUID> {
 Optional<AccountChangeChallenge> findFirstByUserAccountIdAndChangeTypeOrderByIssuedAtDesc(UUID account,AccountChangeType type);
 List<AccountChangeChallenge> findByUserAccountIdAndChangeTypeAndUsedAtIsNullAndRevokedAtIsNull(UUID account,AccountChangeType type);
 long countByUserAccountIdAndChangeTypeAndIssuedAtAfter(UUID account,AccountChangeType type,Instant after);
}
