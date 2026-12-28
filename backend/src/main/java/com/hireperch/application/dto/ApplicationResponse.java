package com.hireperch.application.dto;

import com.hireperch.application.ApplicationStatus;
import com.hireperch.application.JobApplication;
import com.hireperch.application.Source;
import com.hireperch.application.WorkMode;
import java.time.Instant;
import java.util.UUID;

public record ApplicationResponse(
    UUID id,
    CompanyRef company,
    String title,
    String jobUrl,
    Source source,
    ApplicationStatus status,
    int boardPosition,
    WorkMode workMode,
    String location,
    Integer salaryMin,
    Integer salaryMax,
    String currency,
    String description,
    String notes,
    UUID resumeId,
    Instant appliedAt,
    Instant lastActivityAt,
    Instant createdAt,
    Instant updatedAt) {

  public static ApplicationResponse from(JobApplication a) {
    var c = a.getCompany();
    return new ApplicationResponse(
        a.getId(),
        new CompanyRef(c.getId(), c.getName(), c.getWebsite()),
        a.getTitle(),
        a.getJobUrl(),
        a.getSource(),
        a.getStatus(),
        a.getBoardPosition(),
        a.getWorkMode(),
        a.getLocation(),
        a.getSalaryMin(),
        a.getSalaryMax(),
        a.getCurrency(),
        a.getDescription(),
        a.getNotes(),
        a.getResumeId(),
        a.getAppliedAt(),
        a.getLastActivityAt(),
        a.getCreatedAt(),
        a.getUpdatedAt());
  }
}
