package com.hireperch.application.dto;

import com.hireperch.application.ApplicationStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Target column and 0-based index in it. An index past the end appends. */
public record MoveRequest(@NotNull ApplicationStatus status, @NotNull @Min(0) Integer position) {}
