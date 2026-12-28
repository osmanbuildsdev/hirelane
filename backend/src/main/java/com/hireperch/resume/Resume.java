package com.hireperch.resume;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "resumes")
public class Resume {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "user_id", nullable = false, updatable = false)
  private UUID userId;

  @Column(nullable = false)
  private String label;

  /** Storage key (a generated file name), never a user-supplied path. */
  @Column(name = "file_path", nullable = false, updatable = false)
  private String filePath;

  @Column(name = "extracted_text")
  private String extractedText;

  @Column(name = "is_default", nullable = false)
  private boolean isDefault;

  @Column(name = "original_filename")
  private String originalFilename;

  @Column(name = "size_bytes")
  private Long sizeBytes;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  protected Resume() {}

  public Resume(
      UUID userId,
      String label,
      String filePath,
      String extractedText,
      String originalFilename,
      long sizeBytes) {
    this.userId = userId;
    this.label = label;
    this.filePath = filePath;
    this.extractedText = extractedText;
    this.originalFilename = originalFilename;
    this.sizeBytes = sizeBytes;
  }

  @PrePersist
  void onCreate() {
    createdAt = Instant.now();
  }

  public UUID getId() {
    return id;
  }

  public UUID getUserId() {
    return userId;
  }

  public String getLabel() {
    return label;
  }

  public void setLabel(String label) {
    this.label = label;
  }

  public String getFilePath() {
    return filePath;
  }

  public String getExtractedText() {
    return extractedText;
  }

  public boolean isDefault() {
    return isDefault;
  }

  public void setDefault(boolean isDefault) {
    this.isDefault = isDefault;
  }

  public String getOriginalFilename() {
    return originalFilename;
  }

  public Long getSizeBytes() {
    return sizeBytes;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }
}
