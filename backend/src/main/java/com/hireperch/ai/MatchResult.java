package com.hireperch.ai;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.ColumnTransformer;

@Entity
@Table(name = "match_results")
public class MatchResult {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "application_id", nullable = false, updatable = false)
  private UUID applicationId;

  @Column(name = "resume_id", nullable = false, updatable = false)
  private UUID resumeId;

  @Column(nullable = false, updatable = false)
  private int score;

  @ColumnTransformer(write = "?::jsonb")
  @Column(name = "matched_keywords", columnDefinition = "jsonb", updatable = false)
  private String matchedKeywords;

  @ColumnTransformer(write = "?::jsonb")
  @Column(name = "missing_keywords", columnDefinition = "jsonb", updatable = false)
  private String missingKeywords;

  @ColumnTransformer(write = "?::jsonb")
  @Column(columnDefinition = "jsonb", updatable = false)
  private String suggestions;

  @Column(updatable = false)
  private String model;

  @Column(name = "input_hash", updatable = false)
  private String inputHash;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  protected MatchResult() {}

  public MatchResult(
      UUID applicationId,
      UUID resumeId,
      int score,
      String matchedKeywords,
      String missingKeywords,
      String suggestions,
      String model,
      String inputHash) {
    this.applicationId = applicationId;
    this.resumeId = resumeId;
    this.score = score;
    this.matchedKeywords = matchedKeywords;
    this.missingKeywords = missingKeywords;
    this.suggestions = suggestions;
    this.model = model;
    this.inputHash = inputHash;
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

  public UUID getResumeId() {
    return resumeId;
  }

  public int getScore() {
    return score;
  }

  public String getMatchedKeywords() {
    return matchedKeywords;
  }

  public String getMissingKeywords() {
    return missingKeywords;
  }

  public String getSuggestions() {
    return suggestions;
  }

  public String getModel() {
    return model;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
