package com.hireperch.auth;

import java.time.Clock;
import java.time.Duration;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class RefreshTokenCleanupJob {

  private final RefreshTokenRepository refreshTokens;
  private final Clock clock;

  RefreshTokenCleanupJob(RefreshTokenRepository refreshTokens, Clock clock) {
    this.refreshTokens = refreshTokens;
    this.clock = clock;
  }

  /** Daily at 03:15; keeps a week of expired rows for reuse detection. */
  @Scheduled(cron = "0 15 3 * * *")
  @Transactional
  void purgeExpired() {
    refreshTokens.deleteExpiredBefore(clock.instant().minus(Duration.ofDays(7)));
  }
}
