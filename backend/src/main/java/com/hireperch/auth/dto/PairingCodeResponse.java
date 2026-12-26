package com.hireperch.auth.dto;

import java.time.Instant;

/** A one-time code for the browser extension, shown to the user in the web app. */
public record PairingCodeResponse(String code, Instant expiresAt) {}
