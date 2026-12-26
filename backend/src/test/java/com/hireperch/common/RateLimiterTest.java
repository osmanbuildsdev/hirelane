package com.hireperch.common;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class RateLimiterTest {

  final AtomicLong now = new AtomicLong(1_000_000);
  final Clock clock =
      new Clock() {
        @Override
        public ZoneOffset getZone() {
          return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
          return this;
        }

        @Override
        public Instant instant() {
          return Instant.ofEpochMilli(now.get());
        }
      };

  @Test
  void blocksPastTheLimitAndRecoversAfterTheWindow() {
    var limiter = new RateLimiter(clock, true);
    for (int i = 0; i < 3; i++) limiter.check("k", 3, Duration.ofMinutes(1));
    assertThatThrownBy(() -> limiter.check("k", 3, Duration.ofMinutes(1)))
        .isInstanceOf(TooManyRequestsException.class);
    assertThatNoException().isThrownBy(() -> limiter.check("other", 3, Duration.ofMinutes(1)));
    now.addAndGet(Duration.ofMinutes(1).toMillis() + 1);
    assertThatNoException().isThrownBy(() -> limiter.check("k", 3, Duration.ofMinutes(1)));
  }

  @Test
  void canBeSwitchedOff() {
    var limiter = new RateLimiter(clock, false);
    for (int i = 0; i < 100; i++) limiter.check("k", 1, Duration.ofMinutes(1));
  }
}
