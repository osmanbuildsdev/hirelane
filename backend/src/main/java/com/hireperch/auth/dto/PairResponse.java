package com.hireperch.auth.dto;

/** Tokens for the extension, and the account they belong to so it can show who is signed in. */
public record PairResponse(
    String email, String accessToken, String refreshToken, String tokenType, long expiresIn) {}
