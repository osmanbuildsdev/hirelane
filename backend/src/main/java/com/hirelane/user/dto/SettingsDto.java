package com.hirelane.user.dto;

import com.hirelane.user.AiProvider;

public record SettingsDto(int followUpDays, boolean emailNotifications, AiProvider aiProvider) {}
