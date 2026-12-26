package com.hireperch.capture;

import com.hireperch.application.ApplicationService;
import com.hireperch.application.ApplicationStatus;
import com.hireperch.application.dto.CreateApplicationRequest;
import com.hireperch.common.CurrentUser;
import jakarta.validation.Valid;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Entry point for the browser extension. Creates a SAVED application, or returns the existing one.
 */
@RestController
public class CaptureController {

  private final ApplicationService applications;

  public CaptureController(ApplicationService applications) {
    this.applications = applications;
  }

  @PostMapping("/api/v1/capture")
  public ResponseEntity<CaptureResponse> capture(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CaptureRequest req) {
    UUID userId = CurrentUser.id(jwt);
    String url = JobUrls.normalize(req.url());

    var existing = applications.findByJobUrl(userId, url);
    if (existing.isPresent()) return ResponseEntity.ok(new CaptureResponse(false, existing.get()));

    var source = req.source() != null ? req.source() : JobUrls.sourceFor(url);
    var create =
        new CreateApplicationRequest(
            req.companyName(),
            req.companyWebsite(),
            req.title(),
            url,
            source,
            ApplicationStatus.SAVED,
            req.workMode(),
            req.location(),
            req.salaryMin(),
            req.salaryMax(),
            req.currency(),
            req.description(),
            null,
            null);
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("via", "EXTENSION");
    var created = applications.create(userId, create, payload);
    return ResponseEntity.status(HttpStatus.CREATED).body(new CaptureResponse(true, created));
  }
}
