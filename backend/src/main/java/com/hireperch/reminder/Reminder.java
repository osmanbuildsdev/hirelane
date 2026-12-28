package com.hireperch.reminder;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Rows are created by {@link ReminderService#generateDue()} in SQL; the app only updates them. */
@Entity
@Table(name = "reminders")
public class Reminder {

  @Id private UUID id;

  @Column(name = "user_id", nullable = false, updatable = false)
  private UUID userId;

  @Column(name = "application_id", nullable = false, updatable = false)
  private UUID applicationId;

  @Column(name = "due_at", nullable = false)
  private Instant dueAt;

  private String message;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private ReminderStatus status;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  protected Reminder() {}

  public UUID getId() {
    return id;
  }

  public UUID getUserId() {
    return userId;
  }

  public UUID getApplicationId() {
    return applicationId;
  }

  public Instant getDueAt() {
    return dueAt;
  }

  public ReminderStatus getStatus() {
    return status;
  }

  public void resolve(ReminderStatus next) {
    this.status = next;
  }

  public void snoozeUntil(Instant until) {
    this.dueAt = until;
  }
}
