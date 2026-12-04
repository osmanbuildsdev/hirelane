package com.hirelane.user.dto;

import java.time.Instant;
import java.util.UUID;

public record MeResponse(
    UUID id,
    String email,
    String fullName,
    String locale,
    Instant createdAt,
    SettingsDto settings) {}
