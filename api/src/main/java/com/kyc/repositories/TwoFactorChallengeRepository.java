package com.kyc.repositories;

import com.kyc.entities.TwoFactorChallenge;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TwoFactorChallengeRepository extends JpaRepository<TwoFactorChallenge, UUID> {

    Optional<TwoFactorChallenge> findByTokenHash(String tokenHash);

    List<TwoFactorChallenge> findByUserIdAndPurposeAndConsumedAtIsNull(UUID userId, String purpose);

    List<TwoFactorChallenge> findByUserIdAndConsumedAtIsNull(UUID userId);

    Optional<TwoFactorChallenge> findFirstByUserIdAndPurposeAndConsumedAtIsNullOrderByCreatedAtDesc(
            UUID userId, String purpose);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from TwoFactorChallenge c where c.createdAt < :cutoff")
    int deleteByCreatedAtBefore(@Param("cutoff") Instant cutoff);
}
