package com.hireperch.application;

import com.hireperch.application.dto.ApplicationResponse;
import com.hireperch.application.dto.CreateApplicationRequest;
import com.hireperch.application.dto.EventResponse;
import com.hireperch.application.dto.MoveRequest;
import com.hireperch.application.dto.NoteRequest;
import com.hireperch.application.dto.UpdateApplicationRequest;
import com.hireperch.common.CurrentUser;
import com.hireperch.common.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/applications")
public class ApplicationController {

  private final ApplicationService service;

  public ApplicationController(ApplicationService service) {
    this.service = service;
  }

  @GetMapping
  public PageResponse<ApplicationResponse> list(
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam(required = false) List<ApplicationStatus> status,
      @RequestParam(required = false) Source source,
      @RequestParam(required = false) String q,
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "25") @Min(1) @Max(100) int size,
      @RequestParam(defaultValue = "lastActivityAt,desc") String sort) {
    return service.list(
        CurrentUser.id(jwt), new ApplicationService.ListQuery(status, source, q, page, size, sort));
  }

  /** Every application of the user, ordered by column and position, for the kanban board. */
  @GetMapping("/board")
  public List<ApplicationResponse> board(@AuthenticationPrincipal Jwt jwt) {
    return service.board(CurrentUser.id(jwt));
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public ApplicationResponse create(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateApplicationRequest request) {
    return service.create(CurrentUser.id(jwt), request);
  }

  @GetMapping("/{id}")
  public ApplicationResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
    return service.get(CurrentUser.id(jwt), id);
  }

  @PatchMapping("/{id}")
  public ApplicationResponse update(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID id,
      @Valid @RequestBody UpdateApplicationRequest request) {
    return service.update(CurrentUser.id(jwt), id, request);
  }

  @PatchMapping("/{id}/move")
  public ApplicationResponse move(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID id,
      @Valid @RequestBody MoveRequest request) {
    return service.move(CurrentUser.id(jwt), id, request);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
    service.delete(CurrentUser.id(jwt), id);
  }

  @GetMapping("/{id}/events")
  public List<EventResponse> events(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
    return service.events(CurrentUser.id(jwt), id);
  }

  @PostMapping("/{id}/notes")
  @ResponseStatus(HttpStatus.CREATED)
  public EventResponse addNote(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID id,
      @Valid @RequestBody NoteRequest request) {
    return service.addNote(CurrentUser.id(jwt), id, request.text());
  }
}
