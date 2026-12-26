package com.hireperch.reminder;

import com.hireperch.common.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reminders")
public class ReminderController {

  public record ResolveRequest(@NotNull ReminderStatus status) {}

  public record SnoozeRequest(@NotNull @Min(1) @Max(30) Integer days) {}

  private final ReminderService service;

  public ReminderController(ReminderService service) {
    this.service = service;
  }

  /** Pending reminders that are due now. */
  @GetMapping
  public List<ReminderResponse> due(@AuthenticationPrincipal Jwt jwt) {
    return service.due(CurrentUser.id(jwt));
  }

  @PatchMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void resolve(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID id,
      @Valid @RequestBody ResolveRequest req) {
    service.resolve(CurrentUser.id(jwt), id, req.status());
  }

  @PostMapping("/{id}/snooze")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void snooze(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID id,
      @Valid @RequestBody SnoozeRequest req) {
    service.snooze(CurrentUser.id(jwt), id, req.days());
  }
}
