package com.hireperch.resume.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * @param hasText false for scanned PDFs without a text layer; AI matching needs text.
 * @param usedIn number of applications this résumé was sent with
 * @param repliedTo how many of those heard back (interview, offer or rejection)
 */
public record ResumeResponse(
    UUID id,
    String label,
    String originalFilename,
    Long sizeBytes,
    boolean isDefault,
    boolean hasText,
    long usedIn,
    long repliedTo,
    Instant createdAt) {}
