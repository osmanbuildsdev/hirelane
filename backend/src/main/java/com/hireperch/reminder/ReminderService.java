package com.hireperch.reminder;

import com.hireperch.common.NotFoundException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReminderService {

  private static final Logger log = LoggerFactory.getLogger(ReminderService.class);

  private final ReminderRepository reminders;
  private final Clock clock;

  public ReminderService(ReminderRepository reminders, Clock clock) {
    this.reminders = reminders;
    this.clock = clock;
  }

  /** Creates due reminders and closes moot ones. Scheduling and locking live in ReminderJob. */
  @Transactional
  public void generateDue() {
    int closed = reminders.closeStale();
    int created = reminders.generateDue();
    if (created > 0 || closed > 0)
      log.info("Follow-up reminders: {} created, {} closed", created, closed);
  }

  @Transactional
  public List<ReminderResponse> due(UUID userId) {
    reminders.closeStale();
    Instant now = clock.instant();
    return reminders.findDue(userId, now).stream()
        .map(r ->
            new ReminderResponse(
                (UUID) r[0],
                (UUID) r[1],
                (String) r[2],
                (String) r[3],
                (Instant) r[4],
                Math.max(0, Duration.between((Instant) r[5], now).toDays())))
        .toList();
  }

  @Transactional
  public void resolve(UUID userId, UUID id, ReminderStatus status) {
    if (status == ReminderStatus.PENDING)
      throw new com.hireperch.common.BadRequestException("Use snooze to postpone");
    load(userId, id).resolve(status);
  }

  @Transactional
  public void snooze(UUID userId, UUID id, int days) {
    load(userId, id).snoozeUntil(clock.instant().plus(Duration.ofDays(days)));
  }

  private Reminder load(UUID userId, UUID id) {
    return reminders
        .findByIdAndUserId(id, userId)
        .orElseThrow(() -> new NotFoundException("Reminder not found"));
  }
}
