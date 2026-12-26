package com.hireperch.application.dto;

import com.hireperch.application.ApplicationStatus;
import com.hireperch.application.Source;
import com.hireperch.application.WorkMode;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CreateApplicationRequest(
    @NotBlank @Size(max = 200) String companyName,
    @Size(max = 500) @Pattern(regexp = Patterns.HTTP_URL, message = "must be an http(s) URL")
        String companyWebsite,
    @NotBlank @Size(max = 200) String title,
    @Size(max = 1000) @Pattern(regexp = Patterns.HTTP_URL, message = "must be an http(s) URL")
        String jobUrl,
    Source source,
    ApplicationStatus status,
    WorkMode workMode,
    @Size(max = 200) String location,
    @PositiveOrZero Integer salaryMin,
    @PositiveOrZero Integer salaryMax,
    @Pattern(regexp = "[A-Z]{3}", message = "must be an ISO 4217 code like TRY") String currency,
    @Size(max = 50_000) String description,
    @Size(max = 10_000) String notes,
    /** Omit to attach the user's default résumé. */
    UUID resumeId) {

  @AssertTrue(message = "salaryMin must not exceed salaryMax")
  public boolean isSalaryRangeValid() {
    return salaryMin == null || salaryMax == null || salaryMin <= salaryMax;
  }
}
