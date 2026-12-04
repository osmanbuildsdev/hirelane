package com.hirelane.autofill;

import com.hirelane.ai.AiClient;
import com.hirelane.ai.AiStatusService;
import com.hirelane.ai.KeywordExtractor;
import com.hirelane.application.ApplicationService;
import com.hirelane.application.dto.ApplicationResponse;
import com.hirelane.autofill.dto.AnswerDrafts;
import com.hirelane.autofill.dto.AutofillRequest;
import com.hirelane.autofill.dto.AutofillRequest.Question;
import com.hirelane.autofill.dto.AutofillResponse;
import com.hirelane.autofill.dto.AutofillResponse.Answer;
import com.hirelane.capture.JobUrls;
import com.hirelane.common.BadRequestException;
import com.hirelane.profile.BankAnswerService;
import com.hirelane.profile.ProfileService;
import com.hirelane.profile.dto.BankAnswerResponse;
import com.hirelane.resume.ResumeService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Writes answers to open application questions, tailored to one posting, from the user's profile,
 * résumé and answer bank. Inputs are read in short transactions; the model runs outside them.
 */
@Service
public class AutofillService {

  /** Length cap for a free-text field that declares no maxlength. */
  static final int DEFAULT_MAX_LENGTH = 2000;

  private static final Set<String> CONFIDENCE = Set.of("high", "medium", "low");
  private static final TypeReference<Map<String, Object>> MAP = new TypeReference<>() {};

  private final ApplicationService applications;
  private final ResumeService resumes;
  private final ProfileService profiles;
  private final BankAnswerService bank;
  private final KeywordExtractor keywords;
  private final AiClient ai;
  private final AiStatusService status;
  private final JsonMapper json;
  private final Resource template;

  public AutofillService(
      ApplicationService applications,
      ResumeService resumes,
      ProfileService profiles,
      BankAnswerService bank,
      KeywordExtractor keywords,
      AiClient ai,
      AiStatusService status,
      JsonMapper json,
      @Value("classpath:prompts/answers.st") Resource template) {
    this.applications = applications;
    this.resumes = resumes;
    this.profiles = profiles;
    this.bank = bank;
    this.keywords = keywords;
    this.ai = ai;
    this.status = status;
    this.json = json;
    this.template = template;
  }

  public AutofillResponse answer(UUID userId, AutofillRequest req) {
    ai.requireEnabled();
    ApplicationResponse app = findApplication(userId, req);
    var job = req.job();

    String company =
        firstNonBlank(
            app == null ? null : app.company().name(), job == null ? null : job.companyName());
    String title =
        firstNonBlank(app == null ? null : app.title(), job == null ? null : job.title());
    String jobText =
        ai.truncate(
            firstNonBlank(
                app == null ? null : app.description(), job == null ? null : job.description()));

    UUID resumeId =
        app != null && app.resumeId() != null ? app.resumeId() : resumes.defaultResumeId(userId);
    String resumeText =
        resumeId == null ? "" : ai.truncate(resumes.load(userId, resumeId).getExtractedText());

    var profile = profiles.get(userId).forAi();
    List<BankAnswerResponse> answers = bank.list(userId);
    if (profile.isEmpty() && answers.isEmpty() && resumeText.isBlank()) {
      throw new BadRequestException(
          "Fill in your profile, add answers or upload a résumé first, so there is something to answer from");
    }

    Map<String, UUID> refs = new LinkedHashMap<>();
    StringBuilder bankText = new StringBuilder();
    for (BankAnswerResponse a : answers) {
      String ref = "B" + (refs.size() + 1);
      refs.put(ref, a.id());
      bankText.append('[').append(ref).append("] Q: ").append(oneLine(a.question())).append('\n');
      bankText.append("A: ").append(a.answer().strip()).append("\n\n");
    }
    String profileText = profileJson(profile);

    Map<String, Object> params = new HashMap<>();
    params.put("company", orNone(company));
    params.put("title", orNone(title));
    params.put("job", orNone(jobText));
    params.put("profile", orNone(profileText));
    params.put("resume", orNone(resumeText));
    params.put("bank", orNone(bankText.toString().strip()));
    params.put("questions", formatQuestions(req.questions()));

    AnswerDrafts drafts = ai.call("autofill", template, params, AnswerDrafts.class);

    Set<String> known =
        keywords.extract(String.join("\n", profileText, resumeText, bankText, jobText));
    return new AutofillResponse(
        app == null ? null : app.id(),
        status.modelId(),
        sanitize(drafts, req.questions(), refs, known, keywords::extract));
  }

  private ApplicationResponse findApplication(UUID userId, AutofillRequest req) {
    if (req.applicationId() != null) return applications.get(userId, req.applicationId());
    if (req.job() == null || req.job().url() == null || req.job().url().isBlank()) return null;
    return applications.findByJobUrl(userId, JobUrls.normalize(req.job().url())).orElse(null);
  }

  /**
   * Never trust model output blindly: one answer per asked question in the asked order, options
   * kept to the allowed values, lengths capped, unknown bank refs dropped, and an answer naming a
   * technology that appears in none of the sources is marked low confidence.
   */
  static List<Answer> sanitize(
      AnswerDrafts drafts,
      List<Question> questions,
      Map<String, UUID> refs,
      Set<String> knownKeywords,
      Function<String, Set<String>> extractKeywords) {
    Map<String, AnswerDrafts.Draft> byId = new HashMap<>();
    if (drafts != null && drafts.answers() != null) {
      for (var d : drafts.answers()) {
        if (d != null && d.id() != null) byId.putIfAbsent(d.id().strip(), d);
      }
    }
    List<Answer> out = new ArrayList<>();
    for (Question q : questions) {
      var d = byId.get(q.id());
      String text = d == null || d.answer() == null ? "" : d.answer().strip();
      String confidence = d == null ? "low" : normalizeConfidence(d.confidence());

      if (q.options() != null && !q.options().isEmpty()) {
        text = matchOption(text, q.options());
      } else {
        text = clip(text, q.maxLength() != null ? q.maxLength() : DEFAULT_MAX_LENGTH);
        if (!text.isEmpty()) {
          Set<String> unsupported = new HashSet<>(extractKeywords.apply(text));
          unsupported.removeAll(knownKeywords);
          if (!unsupported.isEmpty()) confidence = "low";
        }
      }
      if (text.isEmpty()) confidence = "low";

      List<UUID> used =
          d == null || d.usedBankRefs() == null
              ? List.of()
              : d.usedBankRefs().stream()
                  .filter(Objects::nonNull)
                  .map(r -> refs.get(r.strip().toUpperCase(Locale.ROOT)))
                  .filter(Objects::nonNull)
                  .distinct()
                  .toList();
      out.add(new Answer(q.id(), text, confidence, used));
    }
    return out;
  }

  /** The allowed option the model picked, compared loosely; empty when it picked none. */
  static String matchOption(String text, List<String> options) {
    String want = looseKey(text);
    if (want.isEmpty()) return "";
    for (String o : options) {
      if (o != null && looseKey(o).equals(want)) return o;
    }
    return "";
  }

  /** Cuts to {@code max} characters, at a word boundary when one is near. */
  static String clip(String text, int max) {
    if (text.length() <= max) return text;
    String cut = text.substring(0, max);
    int space = cut.lastIndexOf(' ');
    if (space > max - 40 && space > 0) cut = cut.substring(0, space);
    return cut.strip();
  }

  private static String normalizeConfidence(String c) {
    if (c == null) return "medium";
    String v = c.strip().toLowerCase(Locale.ROOT);
    return CONFIDENCE.contains(v) ? v : "medium";
  }

  private static String looseKey(String s) {
    return s == null
        ? ""
        : s.strip().replaceAll("[.!\"'\\s]+$", "").replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
  }

  private String profileJson(Object profile) {
    Map<String, Object> map = json.convertValue(profile, MAP);
    map.values().removeIf(v -> v == null || (v instanceof List<?> l && l.isEmpty()));
    return map.isEmpty() ? "" : json.writeValueAsString(map);
  }

  static String formatQuestions(List<Question> questions) {
    StringBuilder sb = new StringBuilder();
    for (Question q : questions) {
      sb.append("- id: ").append(oneLine(q.id())).append('\n');
      sb.append("  type: ").append(q.type() == null ? "text" : oneLine(q.type())).append('\n');
      if (q.maxLength() != null) sb.append("  maxLength: ").append(q.maxLength()).append('\n');
      if (q.options() != null && !q.options().isEmpty()) {
        sb.append("  options: ");
        sb.append(
            String.join(
                " | ",
                q.options().stream()
                    .filter(Objects::nonNull)
                    .map(AutofillService::oneLine)
                    .toList()));
        sb.append('\n');
      }
      sb.append("  question: ").append(oneLine(q.label())).append('\n');
    }
    return sb.toString().strip();
  }

  private static String oneLine(String s) {
    return s == null ? "" : s.replaceAll("\\s+", " ").strip();
  }

  private static String firstNonBlank(String a, String b) {
    if (a != null && !a.isBlank()) return a;
    return b != null && !b.isBlank() ? b : null;
  }

  private static String orNone(String s) {
    return s == null || s.isBlank() ? "none" : s;
  }
}
