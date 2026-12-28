package com.hireperch.profile;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.ColumnTransformer;

@Entity
@Table(name = "profiles")
public class Profile {

  @Id
  @Column(name = "user_id")
  private UUID userId;

  /** {@link ProfileData} as JSON. */
  @ColumnTransformer(write = "?::jsonb")
  @Column(columnDefinition = "jsonb", nullable = false)
  private String data;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  protected Profile() {}

  public Profile(UUID userId, String data) {
    this.userId = userId;
    this.data = data;
  }

  @PrePersist
  @PreUpdate
  void touch() {
    updatedAt = Instant.now();
  }

  public UUID getUserId() {
    return userId;
  }

  public String getData() {
    return data;
  }

  public void setData(String data) {
    this.data = data;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }
}
