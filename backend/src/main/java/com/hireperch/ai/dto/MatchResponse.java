package com.hireperch.ai.dto;

import java.util.List;

/** Structured output the model must return. */
public record MatchResponse(
    int score,
    List<String> matchedKeywords,
    List<String> missingKeywords,
    List<String> suggestions) {}
