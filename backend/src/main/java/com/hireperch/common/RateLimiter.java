package com.hireperch.common;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * In-memory sliding-window limiter. Enough for a single self-hosted instance; swap for a shared
 * store (Bucket4j + Redis/JDBC) if HirePerch ever runs as several replicas.
 */
@Component
public class RateLimiter {

  private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();
  private final Clock clock;
  private final boolean enabled;

  public RateLimiter(Clock clock, @Value("${hireperch.rate-limit.enabled:true}") boolean enabled) {
    this.clock = clock;
    this.enabled = enabled;
  }

  /** Records a hit and throws {@link TooManyRequestsException} past {@code limit} per window. */
  public void check(String key, int limit, Duration window) {
    if (!enabled) return;
    long now = clock.millis();
    long cutoff = now - window.toMillis();
    Deque<Long> q = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
    synchronized (q) {
      while (!q.isEmpty() && q.peekFirst() <= cutoff) q.pollFirst();
      if (q.size() >= limit) {
        long retryAfter = Math.max(1, (q.peekFirst() + window.toMillis() - now + 999) / 1000);
        throw new TooManyRequestsException(retryAfter);
      }
      q.addLast(now);
    }
    if (hits.size() > 50_000) hits.entrySet().removeIf(e -> e.getValue().isEmpty());
  }
}
