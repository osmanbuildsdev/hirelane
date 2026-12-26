package com.hireperch.reminder;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Hourly by default. ShedLock keeps it to one run when several instances share the database; the
 * lock is kept separate from {@link ReminderService} so direct calls are never skipped.
 */
@Component
class ReminderJob {

  private final ReminderService reminders;

  ReminderJob(ReminderService reminders) {
    this.reminders = reminders;
  }

  /** Also once at startup, so a restarted server does not wait up to an hour for reminders. */
  @EventListener(ApplicationReadyEvent.class)
  @Scheduled(cron = "${hireperch.reminders.cron}")
  @SchedulerLock(name = "followUpReminders", lockAtMostFor = "10m", lockAtLeastFor = "1m")
  void run() {
    reminders.generateDue();
  }
}
