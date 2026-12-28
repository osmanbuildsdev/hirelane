package com.hireperch.ai.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record MatchResultResponse(
    UUID id,
    UUID applicationId,
    UUID resumeId,
    int score,
    List<String> matchedKeywords,
    List<String> missingKeywords,
    List<String> suggestions,
    String model,
    boolean cached,
    Instant createdAt) {}
