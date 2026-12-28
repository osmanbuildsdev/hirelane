package com.hireperch.common;

import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

/** Resolves the authenticated user's id from the access token subject. */
public final class CurrentUser {

  private CurrentUser() {}

  public static UUID id(Jwt jwt) {
    if (jwt == null) throw new UnauthorizedException("Not authenticated");
    return UUID.fromString(jwt.getSubject());
  }
}
