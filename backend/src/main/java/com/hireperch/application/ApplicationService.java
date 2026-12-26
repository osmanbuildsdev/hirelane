package com.hireperch.application;

import com.hireperch.application.dto.ApplicationResponse;
import com.hireperch.application.dto.CreateApplicationRequest;
import com.hireperch.application.dto.EventResponse;
import com.hireperch.application.dto.MoveRequest;
import com.hireperch.application.dto.UpdateApplicationRequest;
import com.hireperch.common.BadRequestException;
import com.hireperch.common.NotFoundException;
import com.hireperch.common.PageResponse;
import com.hireperch.company.CompanyService;
import com.hireperch.resume.ResumeService;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
public class ApplicationService {

  /** Columns a client may sort the table by, mapped to entity paths. */
  static final Map<String, String> SORTABLE =
      Map.of(
          "lastActivityAt", "lastActivityAt",
          "appliedAt", "appliedAt",
          "createdAt", "createdAt",
          "title", "title",
          "company", "company.name",
          "status", "status");

  public record ListQuery(
      Collection<ApplicationStatus> statuses,
      Source source,
      String q,
      int page,
      int size,
      String sort) {}

  private final JobApplicationRepository applications;
  private final ApplicationEventRepository events;
  private final CompanyService companies;
  private final ResumeService resumes;
  private final JsonMapper json;
  private final Clock clock;

  public ApplicationService(
      JobApplicationRepository applications,
      ApplicationEventRepository events,
      CompanyService companies,
      ResumeService resumes,
      JsonMapper json,
      Clock clock) {
    this.applications = applications;
    this.events = events;
    this.companies = companies;
    this.resumes = resumes;
    this.json = json;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public List<ApplicationResponse> board(UUID userId) {
    return applications.findByUserIdOrderByStatusAscBoardPositionAsc(userId).stream()
        .map(ApplicationResponse::from)
        .toList();
  }

  @Transactional(readOnly = true)
  public PageResponse<ApplicationResponse> list(UUID userId, ListQuery query) {
    Specification<JobApplication> spec = ApplicationSpecs.ownedBy(userId);
    if (query.statuses() != null && !query.statuses().isEmpty()) {
      spec = spec.and(ApplicationSpecs.statusIn(query.statuses()));
    }
    if (query.source() != null) spec = spec.and(ApplicationSpecs.sourceIs(query.source()));
    if (query.q() != null && !query.q().isBlank())
      spec = spec.and(ApplicationSpecs.matches(query.q()));
    var pageable = PageRequest.of(query.page(), query.size(), parseSort(query.sort()));
    return PageResponse.of(applications.findAll(spec, pageable), ApplicationResponse::from);
  }

  @Transactional(readOnly = true)
  public ApplicationResponse get(UUID userId, UUID id) {
    return ApplicationResponse.from(load(userId, id));
  }

  @Transactional
  public ApplicationResponse create(UUID userId, CreateApplicationRequest req) {
    return create(userId, req, null);
  }

  /**
   * @param eventPayload JSON object stored on the CREATED timeline event, e.g. how it was added
   */
  @Transactional
  public ApplicationResponse create(
      UUID userId, CreateApplicationRequest req, Map<String, Object> eventPayload) {
    applications.lockBoard(userId);
    var status = req.status() == null ? ApplicationStatus.SAVED : req.status();
    var company =
        companies.findOrCreate(userId, req.companyName(), blankToNull(req.companyWebsite()));
    var app = new JobApplication(userId, company, req.title().strip(), status);
    app.setJobUrl(blankToNull(req.jobUrl()));
    app.setSource(req.source());
    app.setWorkMode(req.workMode());
    app.setLocation(blankToNull(req.location()));
    app.setSalaryMin(req.salaryMin());
    app.setSalaryMax(req.salaryMax());
    app.setCurrency(blankToNull(req.currency()));
    app.setDescription(blankToNull(req.description()));
    app.setNotes(blankToNull(req.notes()));
    app.setResumeId(
        req.resumeId() != null
            ? requireOwnResume(userId, req.resumeId())
            : resumes.defaultResumeId(userId));
    if (status != ApplicationStatus.SAVED) app.setAppliedAt(clock.instant());
    app.setBoardPosition(applications.countByUserIdAndStatus(userId, status));
    app = applications.save(app);
    events.save(
        ApplicationEvent.created(
            app.getId(),
            status,
            eventPayload == null ? null : json.writeValueAsString(eventPayload)));
    return ApplicationResponse.from(app);
  }

  @Transactional
  public ApplicationResponse update(UUID userId, UUID id, UpdateApplicationRequest req) {
    var app = load(userId, id);
    if (req.companyName() != null && !req.companyName().isBlank()) {
      app.setCompany(companies.findOrCreate(userId, req.companyName(), null));
    }
    if (req.title() != null) {
      if (req.title().isBlank()) throw new BadRequestException("title must not be blank");
      app.setTitle(req.title().strip());
    }
    if (req.jobUrl() != null) app.setJobUrl(blankToNull(req.jobUrl()));
    if (req.source() != null) app.setSource(req.source());
    if (req.workMode() != null) app.setWorkMode(req.workMode());
    if (req.location() != null) app.setLocation(blankToNull(req.location()));
    if (req.salaryMin() != null) app.setSalaryMin(req.salaryMin());
    if (req.salaryMax() != null) app.setSalaryMax(req.salaryMax());
    if (req.currency() != null) app.setCurrency(blankToNull(req.currency()));
    if (req.description() != null) app.setDescription(blankToNull(req.description()));
    if (req.notes() != null) app.setNotes(blankToNull(req.notes()));
    if (Boolean.TRUE.equals(req.clearResume())) app.setResumeId(null);
    else if (req.resumeId() != null) app.setResumeId(requireOwnResume(userId, req.resumeId()));
    if (app.getSalaryMin() != null
        && app.getSalaryMax() != null
        && app.getSalaryMin() > app.getSalaryMax()) {
      throw new BadRequestException("salaryMin must not exceed salaryMax");
    }
    app.touch(clock.instant());
    return ApplicationResponse.from(app);
  }

  /**
   * Moves a card to {@code position} in the {@code status} column, shifting its neighbours. Runs
   * under a per-user advisory lock so two tabs dragging at once cannot produce duplicate positions.
   */
  @Transactional
  public ApplicationResponse move(UUID userId, UUID id, MoveRequest req) {
    applications.lockBoard(userId);
    var app = load(userId, id);
    var from = app.getStatus();
    var to = req.status();
    int fromPos = app.getBoardPosition();

    int columnSize = applications.countByUserIdAndStatus(userId, to) - (from == to ? 1 : 0);
    int toPos = Math.min(req.position(), columnSize);
    if (from == to && fromPos == toPos) return ApplicationResponse.from(app);

    // Park the card outside the column, close the gap it leaves, open one where it lands.
    app.setBoardPosition(-1);
    applications.saveAndFlush(app);
    applications.closeGap(userId, from, fromPos);
    applications.openGap(userId, to, toPos);
    app.setBoardPosition(toPos);

    Instant now = clock.instant();
    if (from != to) {
      app.changeStatus(to, now);
      events.save(ApplicationEvent.statusChanged(app.getId(), from, to));
    }
    return ApplicationResponse.from(applications.saveAndFlush(app));
  }

  @Transactional
  public void delete(UUID userId, UUID id) {
    applications.lockBoard(userId);
    var app = load(userId, id);
    applications.delete(app);
    applications.flush();
    applications.closeGap(userId, app.getStatus(), app.getBoardPosition());
  }

  @Transactional(readOnly = true)
  public List<EventResponse> events(UUID userId, UUID id) {
    load(userId, id);
    return events.findByApplicationIdOrderByCreatedAtDesc(id).stream()
        .map(this::toResponse)
        .toList();
  }

  @Transactional
  public EventResponse addNote(UUID userId, UUID id, String text) {
    var app = load(userId, id);
    app.touch(clock.instant());
    var payload = json.writeValueAsString(Map.of("text", text.strip()));
    return toResponse(events.save(ApplicationEvent.note(app.getId(), payload)));
  }

  @Transactional(readOnly = true)
  public Optional<ApplicationResponse> findByJobUrl(UUID userId, String jobUrl) {
    return applications.findFirstByUserIdAndJobUrl(userId, jobUrl).map(ApplicationResponse::from);
  }

  private UUID requireOwnResume(UUID userId, UUID resumeId) {
    if (!resumes.owns(userId, resumeId)) throw new BadRequestException("Résumé not found");
    return resumeId;
  }

  /** Package-visible for the AI and reminder modules: owner-scoped lookup. */
  public JobApplication loadOwned(UUID userId, UUID id) {
    return load(userId, id);
  }

  private JobApplication load(UUID userId, UUID id) {
    return applications
        .findByIdAndUserId(id, userId)
        .orElseThrow(() -> new NotFoundException("Application not found"));
  }

  private EventResponse toResponse(ApplicationEvent e) {
    String text = null;
    if (e.getType() == EventType.NOTE_ADDED && e.getPayload() != null) {
      text = json.readTree(e.getPayload()).path("text").asString(null);
    }
    return new EventResponse(
        e.getId(), e.getType(), e.getFromStatus(), e.getToStatus(), text, e.getCreatedAt());
  }

  static Sort parseSort(String sort) {
    if (sort == null || sort.isBlank()) return Sort.by(Sort.Direction.DESC, "lastActivityAt");
    String[] parts = sort.split(",", 2);
    String path = SORTABLE.get(parts[0].strip());
    if (path == null) {
      throw new BadRequestException(
          "Cannot sort by '" + parts[0] + "'. Allowed: " + SORTABLE.keySet());
    }
    var direction =
        parts.length > 1 && parts[1].strip().equalsIgnoreCase("asc")
            ? Sort.Direction.ASC
            : Sort.Direction.DESC;
    return Sort.by(direction, path).and(Sort.by(Sort.Direction.DESC, "createdAt"));
  }

  private static String blankToNull(String s) {
    return s == null || s.isBlank() ? null : s.strip();
  }
}
