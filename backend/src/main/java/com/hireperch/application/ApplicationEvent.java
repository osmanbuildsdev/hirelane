package com.hireperch.application;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.ColumnTransformer;

/** Append-only timeline entry for an application. */
@Entity
@Table(name = "application_events")
public class ApplicationEvent {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "application_id", nullable = false, updatable = false)
  private UUID applicationId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, updatable = false)
  private EventType type;

  @Enumerated(EnumType.STRING)
  @Column(name = "from_status", updatable = false)
  private ApplicationStatus fromStatus;

  @Enumerated(EnumType.STRING)
  @Column(name = "to_status", updatable = false)
  private ApplicationStatus toStatus;

  /** Raw JSON object; written through a jsonb cast. */
  @ColumnTransformer(write = "?::jsonb")
  @Column(columnDefinition = "jsonb", updatable = false)
  private String payload;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  protected ApplicationEvent() {}

  private ApplicationEvent(
      UUID applicationId,
      EventType type,
      ApplicationStatus from,
      ApplicationStatus to,
      String payload) {
    this.applicationId = applicationId;
    this.type = type;
    this.fromStatus = from;
    this.toStatus = to;
    this.payload = payload;
  }

  public static ApplicationEvent created(
      UUID applicationId, ApplicationStatus status, String payload) {
    return new ApplicationEvent(applicationId, EventType.CREATED, null, status, payload);
  }

  public static ApplicationEvent statusChanged(
      UUID applicationId, ApplicationStatus from, ApplicationStatus to) {
    return new ApplicationEvent(applicationId, EventType.STATUS_CHANGED, from, to, null);
  }

  public static ApplicationEvent note(UUID applicationId, String payload) {
    return new ApplicationEvent(applicationId, EventType.NOTE_ADDED, null, null, payload);
  }

  @PrePersist
  void onCreate() {
    createdAt = Instant.now();
  }

  public UUID getId() {
    return id;
  }

  public UUID getApplicationId() {
    return applicationId;
  }

  public EventType getType() {
    return type;
  }

  public ApplicationStatus getFromStatus() {
    return fromStatus;
  }

  public ApplicationStatus getToStatus() {
    return toStatus;
  }

  public String getPayload() {
    return payload;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
