package com.hireperch.application.dto;

import com.hireperch.application.ApplicationStatus;
import com.hireperch.application.EventType;
import java.time.Instant;
import java.util.UUID;

/** Timeline entry. {@code text} is set for notes. */
public record EventResponse(
    UUID id,
    EventType type,
    ApplicationStatus fromStatus,
    ApplicationStatus toStatus,
    String text,
    Instant createdAt) {}
