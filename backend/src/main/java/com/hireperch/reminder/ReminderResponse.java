package com.hireperch.reminder;

import java.time.Instant;
import java.util.UUID;

public record ReminderResponse(
    UUID id,
    UUID applicationId,
    String companyName,
    String title,
    Instant dueAt,
    long daysWaiting) {}
