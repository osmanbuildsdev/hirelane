package com.hireperch.ai.dto;

import java.util.UUID;

/** Optional body. Without a résumé id the application's résumé, then the default, is used. */
public record MatchRequest(UUID resumeId, Boolean force) {}
