package com.hireperch.autofill;

import com.hireperch.autofill.dto.AutofillRequest;
import com.hireperch.autofill.dto.AutofillResponse;
import com.hireperch.common.CurrentUser;
import com.hireperch.common.RateLimiter;
import com.hireperch.profile.ProfileData;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** The AI parts of autofill. Plain profile fields are filled by the extension without AI. */
@RestController
public class AutofillController {

  /** Optional body for the profile import. */
  public record ImportRequest(UUID resumeId) {}

  private final AutofillService autofill;
  private final ProfileImportService profileImport;
  private final RateLimiter rateLimiter;

  public AutofillController(
      AutofillService autofill, ProfileImportService profileImport, RateLimiter rateLimiter) {
    this.autofill = autofill;
    this.profileImport = profileImport;
    this.rateLimiter = rateLimiter;
  }

  @PostMapping("/api/v1/autofill/answers")
  public AutofillResponse answers(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AutofillRequest req) {
    UUID userId = CurrentUser.id(jwt);
    rateLimiter.check("autofill:" + userId, 30, Duration.ofMinutes(10));
    return autofill.answer(userId, req);
  }

  @PostMapping("/api/v1/profile/import")
  public ProfileData importFromResume(
      @AuthenticationPrincipal Jwt jwt, @RequestBody(required = false) ImportRequest body) {
    UUID userId = CurrentUser.id(jwt);
    rateLimiter.check("profile-import:" + userId, 10, Duration.ofMinutes(10));
    return profileImport.fromResume(userId, body == null ? null : body.resumeId());
  }
}
