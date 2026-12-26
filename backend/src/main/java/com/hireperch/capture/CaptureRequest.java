package com.hireperch.capture;

import com.hireperch.application.Source;
import com.hireperch.application.WorkMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** What the browser extension read from the open job page, after the user reviewed it. */
public record CaptureRequest(
    @NotBlank
        @Size(max = 1000)
        @Pattern(regexp = "https?://[^\\s]+", message = "must be an http(s) URL")
        String url,
    @NotBlank @Size(max = 200) String title,
    @NotBlank @Size(max = 200) String companyName,
    @Size(max = 500) String companyWebsite,
    @Size(max = 200) String location,
    @Size(max = 50_000) String description,
    Source source,
    WorkMode workMode,
    @PositiveOrZero Integer salaryMin,
    @PositiveOrZero Integer salaryMax,
    @Pattern(regexp = "[A-Z]{3}", message = "must be an ISO 4217 code like TRY") String currency) {}
