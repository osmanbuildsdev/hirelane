package com.hireperch.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
class StartupChecks {

  private static final Logger log = LoggerFactory.getLogger(StartupChecks.class);
  static final String DEV_SECRET_PREFIX = "dev-only-secret";

  private final JwtProperties jwt;

  StartupChecks(JwtProperties jwt) {
    this.jwt = jwt;
  }

  @EventListener(ApplicationReadyEvent.class)
  void warnAboutUnsafeDefaults() {
    if (jwt.secret().startsWith(DEV_SECRET_PREFIX)) {
      log.warn(
          "HIREPERCH_JWT_SECRET is not set: using the development secret. Anyone can forge sessions."
              + " Set it before exposing HirePerch (openssl rand -base64 48).");
    }
  }
}
