package com.kyc.services;

import com.kyc.repositories.TwoFactorChallengeRepository;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class TwoFactorChallengePurgeJob {

    private static final Logger log = LoggerFactory.getLogger(TwoFactorChallengePurgeJob.class);
    private static final Duration RETENTION = Duration.ofHours(24);

    private final TwoFactorChallengeRepository challenges;

    public TwoFactorChallengePurgeJob(TwoFactorChallengeRepository challenges) {
        this.challenges = challenges;
    }

    @Scheduled(cron = "0 15 3 * * *", zone = "UTC")
    @Transactional
    public void purge() {
        purge(Instant.now());
    }

    int purge(Instant now) {
        int deleted = challenges.deleteByCreatedAtBefore(now.minus(RETENTION));
        log.info("two-factor challenge purge deleted={}", deleted);
        return deleted;
    }
}
