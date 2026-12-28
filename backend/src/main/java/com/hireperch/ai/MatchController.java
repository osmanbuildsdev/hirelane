package com.hireperch.ai;

import com.hireperch.ai.dto.AiStatus;
import com.hireperch.ai.dto.MatchRequest;
import com.hireperch.ai.dto.MatchResultResponse;
import com.hireperch.common.CurrentUser;
import com.hireperch.common.RateLimiter;
import java.time.Duration;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MatchController {

  private final MatchService matchService;
  private final AiStatusService statusService;
  private final RateLimiter rateLimiter;

  public MatchController(
      MatchService matchService, AiStatusService statusService, RateLimiter rateLimiter) {
    this.matchService = matchService;
    this.statusService = statusService;
    this.rateLimiter = rateLimiter;
  }

  @GetMapping("/api/v1/ai/status")
  public AiStatus status() {
    return statusService.status();
  }

  @PostMapping("/api/v1/applications/{id}/match")
  public MatchResultResponse match(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID id,
      @RequestBody(required = false) MatchRequest body) {
    UUID userId = CurrentUser.id(jwt);
    rateLimiter.check("match:" + userId, 20, Duration.ofMinutes(10));
    MatchRequest req = body == null ? new MatchRequest(null, false) : body;
    return matchService.match(userId, id, req.resumeId(), Boolean.TRUE.equals(req.force()));
  }

  /** 204 when the application has never been matched. */
  @GetMapping("/api/v1/applications/{id}/match/latest")
  public ResponseEntity<MatchResultResponse> latest(
      @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
    return matchService
        .latest(CurrentUser.id(jwt), id)
        .map(ResponseEntity::ok)
        .orElseGet(() -> ResponseEntity.noContent().build());
  }
}
