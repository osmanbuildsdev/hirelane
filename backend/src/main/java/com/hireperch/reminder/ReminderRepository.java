package com.hireperch.reminder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ReminderRepository extends JpaRepository<Reminder, UUID> {

  Optional<Reminder> findByIdAndUserId(UUID id, UUID userId);

  /** [reminderId, applicationId, companyName, title, dueAt, lastActivityAt]. */
  @Query(
      """
      select r.id, r.applicationId, c.name, a.title, r.dueAt, a.lastActivityAt
      from Reminder r join JobApplication a on a.id = r.applicationId join a.company c
      where r.userId = :userId and r.status = com.hireperch.reminder.ReminderStatus.PENDING
        and r.dueAt <= :now
      order by a.lastActivityAt asc
      """)
  List<Object[]> findDue(UUID userId, Instant now);

  /**
   * One reminder per quiet stretch: an APPLIED application with no activity for the user's
   * follow-up days, and no reminder since its last activity (so a dismissed one stays dismissed).
   */
  @Modifying
  @Query(
      value =
          """
          insert into reminders (id, user_id, application_id, due_at, status, created_at)
          select gen_random_uuid(), a.user_id, a.id, now(), 'PENDING', now()
          from job_applications a
          left join user_settings s on s.user_id = a.user_id
          where a.status = 'APPLIED'
            and a.last_activity_at < now() - make_interval(days => coalesce(s.follow_up_days, 7))
            and not exists (
              select 1 from reminders r
              where r.application_id = a.id
                and (r.status = 'PENDING' or r.created_at >= a.last_activity_at))
          """,
      nativeQuery = true)
  int generateDue();

  /** A reminder is moot once the application moved on or something happened on it. */
  @Modifying
  @Query(
      value =
          """
          update reminders r set status = 'DONE'
          from job_applications a
          where a.id = r.application_id and r.status = 'PENDING'
            and (a.status <> 'APPLIED' or a.last_activity_at > r.created_at)
          """,
      nativeQuery = true)
  int closeStale();
}
