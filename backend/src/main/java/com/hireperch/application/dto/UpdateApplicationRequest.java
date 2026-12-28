package com.hireperch.application.dto;

import com.hireperch.application.Source;
import com.hireperch.application.WorkMode;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.UUID;

/**
 * Partial update. A null field is left unchanged; an empty string clears an optional text field.
 * Status changes go through the move endpoint so the board stays consistent.
 */
public record UpdateApplicationRequest(
    @Size(min = 1, max = 200) String companyName,
    @Size(max = 200) String title,
    @Size(max = 1000) @Pattern(regexp = "|" + Patterns.HTTP_URL, message = "must be an http(s) URL")
        String jobUrl,
    Source source,
    WorkMode workMode,
    @Size(max = 200) String location,
    @PositiveOrZero Integer salaryMin,
    @PositiveOrZero Integer salaryMax,
    @Pattern(regexp = "|[A-Z]{3}", message = "must be an ISO 4217 code like TRY") String currency,
    @Size(max = 50_000) String description,
    @Size(max = 10_000) String notes,
    UUID resumeId,
    /** true detaches the résumé. */
    Boolean clearResume) {}
