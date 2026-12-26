package com.hireperch.user.dto;

import com.hireperch.user.AiProvider;

public record SettingsDto(int followUpDays, boolean emailNotifications, AiProvider aiProvider) {}
