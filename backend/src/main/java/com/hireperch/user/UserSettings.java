package com.hireperch.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "user_settings")
public class UserSettings {

  @Id
  @Column(name = "user_id")
  private UUID userId;

  @Column(name = "follow_up_days", nullable = false)
  private int followUpDays = 7;

  @Column(name = "email_notifications", nullable = false)
  private boolean emailNotifications;

  @Enumerated(EnumType.STRING)
  @Column(name = "ai_provider", nullable = false)
  private AiProvider aiProvider = AiProvider.OLLAMA;

  protected UserSettings() {}

  public UserSettings(UUID userId) {
    this.userId = userId;
  }

  public UUID getUserId() {
    return userId;
  }

  public int getFollowUpDays() {
    return followUpDays;
  }

  public void setFollowUpDays(int followUpDays) {
    this.followUpDays = followUpDays;
  }

  public boolean isEmailNotifications() {
    return emailNotifications;
  }

  public void setEmailNotifications(boolean emailNotifications) {
    this.emailNotifications = emailNotifications;
  }

  public AiProvider getAiProvider() {
    return aiProvider;
  }

  public void setAiProvider(AiProvider aiProvider) {
    this.aiProvider = aiProvider;
  }
}
