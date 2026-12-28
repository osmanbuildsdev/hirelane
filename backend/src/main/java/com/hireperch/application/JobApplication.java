package com.hireperch.application;

import com.hireperch.company.Company;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "job_applications")
public class JobApplication {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(name = "user_id", nullable = false, updatable = false)
  private UUID userId;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "company_id", nullable = false)
  private Company company;

  @Column(nullable = false)
  private String title;

  @Column(name = "job_url")
  private String jobUrl;

  @Enumerated(EnumType.STRING)
  private Source source;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private ApplicationStatus status;

  @Column(name = "board_position", nullable = false)
  private int boardPosition;

  @Enumerated(EnumType.STRING)
  @Column(name = "work_mode")
  private WorkMode workMode;

  private String location;

  @Column(name = "salary_min")
  private Integer salaryMin;

  @Column(name = "salary_max")
  private Integer salaryMax;

  private String currency;

  private String description;

  @Column(name = "resume_id")
  private UUID resumeId;

  @Column(name = "applied_at")
  private Instant appliedAt;

  @Column(name = "last_activity_at")
  private Instant lastActivityAt;

  private String notes;

  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  protected JobApplication() {}

  public JobApplication(UUID userId, Company company, String title, ApplicationStatus status) {
    this.userId = userId;
    this.company = company;
    this.title = title;
    this.status = status;
  }

  @PrePersist
  void onCreate() {
    createdAt = updatedAt = Instant.now();
    if (lastActivityAt == null) lastActivityAt = createdAt;
  }

  @PreUpdate
  void onUpdate() {
    updatedAt = Instant.now();
  }

  /** Records that something happened, which resets the follow-up reminder clock. */
  public void touch(Instant now) {
    lastActivityAt = now;
  }

  public void changeStatus(ApplicationStatus next, Instant now) {
    if (next == ApplicationStatus.APPLIED && appliedAt == null) appliedAt = now;
    status = next;
    touch(now);
  }

  public UUID getId() {
    return id;
  }

  public UUID getUserId() {
    return userId;
  }

  public Company getCompany() {
    return company;
  }

  public void setCompany(Company company) {
    this.company = company;
  }

  public String getTitle() {
    return title;
  }

  public void setTitle(String title) {
    this.title = title;
  }

  public String getJobUrl() {
    return jobUrl;
  }

  public void setJobUrl(String jobUrl) {
    this.jobUrl = jobUrl;
  }

  public Source getSource() {
    return source;
  }

  public void setSource(Source source) {
    this.source = source;
  }

  public ApplicationStatus getStatus() {
    return status;
  }

  public int getBoardPosition() {
    return boardPosition;
  }

  public void setBoardPosition(int boardPosition) {
    this.boardPosition = boardPosition;
  }

  public WorkMode getWorkMode() {
    return workMode;
  }

  public void setWorkMode(WorkMode workMode) {
    this.workMode = workMode;
  }

  public String getLocation() {
    return location;
  }

  public void setLocation(String location) {
    this.location = location;
  }

  public Integer getSalaryMin() {
    return salaryMin;
  }

  public void setSalaryMin(Integer salaryMin) {
    this.salaryMin = salaryMin;
  }

  public Integer getSalaryMax() {
    return salaryMax;
  }

  public void setSalaryMax(Integer salaryMax) {
    this.salaryMax = salaryMax;
  }

  public String getCurrency() {
    return currency;
  }

  public void setCurrency(String currency) {
    this.currency = currency;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  public UUID getResumeId() {
    return resumeId;
  }

  public void setResumeId(UUID resumeId) {
    this.resumeId = resumeId;
  }

  public Instant getAppliedAt() {
    return appliedAt;
  }

  public void setAppliedAt(Instant appliedAt) {
    this.appliedAt = appliedAt;
  }

  public Instant getLastActivityAt() {
    return lastActivityAt;
  }

  public String getNotes() {
    return notes;
  }

  public void setNotes(String notes) {
    this.notes = notes;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }
}
