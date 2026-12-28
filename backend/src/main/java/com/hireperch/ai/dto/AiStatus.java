package com.hireperch.ai.dto;

/** Lets the UI hide AI features when no provider is configured. */
public record AiStatus(boolean enabled, String provider, String model, boolean local) {}
