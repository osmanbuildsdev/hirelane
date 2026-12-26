package com.hireperch.user.dto;

import com.hireperch.user.AiProvider;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Partial update: null fields are left unchanged. */
public record UpdateSettingsRequest(
    @Size(max = 200) String fullName,
    @Pattern(regexp = "en|tr", message = "must be 'en' or 'tr'") String locale,
    @Min(1) @Max(60) Integer followUpDays,
    Boolean emailNotifications,
    AiProvider aiProvider) {}
