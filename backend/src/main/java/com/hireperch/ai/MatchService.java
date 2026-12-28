package com.hireperch.ai;

import com.hireperch.ai.dto.MatchResponse;
import com.hireperch.ai.dto.MatchResultResponse;
import com.hireperch.application.ApplicationService;
import com.hireperch.common.BadRequestException;
import com.hireperch.resume.ResumeService;
import com.hireperch.user.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Résumé vs. posting match. Inputs are read in short transactions and the model is called outside
 * any transaction, so a slow local model never holds a database connection.
 */
@Service
public class MatchService {

  private static final TypeReference<List<String>> STRINGS = new TypeReference<>() {};

  private final ApplicationService applications;
  private final ResumeService resumes;
  private final UserRepository users;
  private final MatchResultRepository results;
  private final KeywordExtractor keywords;
  private final AiStatusService status;
  private final AiClient ai;
  private final JsonMapper json;
  private final Resource promptTemplate;

  public MatchService(
      ApplicationService applications,
      ResumeService resumes,
      UserRepository users,
      MatchResultRepository results,
      KeywordExtractor keywords,
      AiStatusService status,
      AiClient ai,
      JsonMapper json,
      @Value("classpath:prompts/match.st") Resource promptTemplate) {
    this.applications = applications;
    this.resumes = resumes;
    this.users = users;
    this.results = results;
    this.keywords = keywords;
    this.status = status;
    this.ai = ai;
    this.json = json;
    this.promptTemplate = promptTemplate;
  }

  public MatchResultResponse match(
      UUID userId, UUID applicationId, UUID requestedResumeId, boolean force) {
    ai.requireEnabled();

    var app = applications.loadOwned(userId, applicationId);
    UUID resumeId = requestedResumeId != null ? requestedResumeId : app.getResumeId();
    if (resumeId == null) resumeId = resumes.defaultResumeId(userId);
    if (resumeId == null) throw new BadRequestException("Upload a résumé first");
    var resume = resumes.load(userId, resumeId);

    String resumeText = ai.truncate(resume.getExtractedText());
    String jobText = ai.truncate(app.getDescription());
    if (resumeText.isBlank()) {
      throw new BadRequestException(
          "This résumé has no readable text (it may be a scanned image). Upload a text PDF.");
    }
    if (jobText.isBlank())
      throw new BadRequestException("Add the job description to this application first");

    String modelId = status.modelId();
    String hash = sha256(modelId + "\u0000" + resumeText + "\u0000" + jobText);
    if (!force) {
      Optional<MatchResult> cached =
          results.findFirstByApplicationIdAndResumeIdAndInputHashOrderByCreatedAtDesc(
              applicationId, resumeId, hash);
      if (cached.isPresent()) return toResponse(cached.get(), true);
    }

    Set<String> postingKeywords = keywords.extract(jobText);
    String language =
        users
            .findById(userId)
            .map(u -> "tr".equals(u.getLocale()) ? "Turkish" : "English")
            .orElse("English");
    MatchResponse raw = callModel(resumeText, jobText, postingKeywords, language);
    MatchResponse clean = sanitize(raw, postingKeywords, keywords.extract(resumeText));

    MatchResult saved =
        results.save(
            new MatchResult(
                applicationId,
                resumeId,
                clean.score(),
                json.writeValueAsString(clean.matchedKeywords()),
                json.writeValueAsString(clean.missingKeywords()),
                json.writeValueAsString(clean.suggestions()),
                modelId,
                hash));
    return toResponse(saved, false);
  }

  public Optional<MatchResultResponse> latest(UUID userId, UUID applicationId) {
    applications.loadOwned(userId, applicationId);
    return results
        .findFirstByApplicationIdOrderByCreatedAtDesc(applicationId)
        .map(r -> toResponse(r, true));
  }

  private MatchResponse callModel(
      String resume, String job, Set<String> postingKeywords, String language) {
    Map<String, Object> params =
        Map.of(
            "resume", resume,
            "job", job,
            "postingKeywords",
                postingKeywords.isEmpty() ? "none" : String.join(", ", postingKeywords),
            "language", language);
    return ai.call("match", promptTemplate, params, MatchResponse.class);
  }

  /** Never trust model output blindly: clamp, dedupe, cap, and fall back to the parser. */
  static MatchResponse sanitize(
      MatchResponse r, Set<String> postingKeywords, Set<String> resumeKeywords) {
    int score = Math.max(0, Math.min(100, r.score()));
    List<String> matched = clean(r.matchedKeywords(), 15);
    List<String> missing = clean(r.missingKeywords(), 10);
    if (matched.isEmpty() && missing.isEmpty()) {
      matched = postingKeywords.stream().filter(resumeKeywords::contains).limit(15).toList();
      missing =
          postingKeywords.stream().filter(k -> !resumeKeywords.contains(k)).limit(10).toList();
    }
    // Small models list a skill as missing while matching it ("Spring" next to "Spring Boot"), or
    // miss it in the résumé text. Neither is missing, and advice to add it is wrong too.
    List<String> found = matched;
    List<String> notMissing =
        missing.stream()
            .filter(k -> covered(k, found) || containsIgnoreCase(resumeKeywords, k))
            .toList();
    missing = missing.stream().filter(k -> !notMissing.contains(k)).toList();
    List<String> suggestions =
        clean(r.suggestions(), 10).stream()
            .filter(s -> notMissing.stream().noneMatch(k -> quotes(s, k)))
            .limit(3)
            .toList();
    return new MatchResponse(score, matched, missing, suggestions);
  }

  /** True when a matched keyword contains this one, e.g. "Spring Boot" covers "Spring". */
  private static boolean covered(String keyword, List<String> matched) {
    String k = keyword.toLowerCase(Locale.ROOT);
    return matched.stream().anyMatch(m -> m.toLowerCase(Locale.ROOT).contains(k));
  }

  private static boolean containsIgnoreCase(Set<String> set, String value) {
    return set.stream().anyMatch(s -> s.equalsIgnoreCase(value));
  }

  /** The suggestion names the keyword in quotes: 'Spring' or "Spring". */
  private static boolean quotes(String suggestion, String keyword) {
    String s = suggestion.toLowerCase(Locale.ROOT);
    String k = keyword.toLowerCase(Locale.ROOT);
    return s.contains("'" + k + "'") || s.contains("\"" + k + "\"");
  }

  private static List<String> clean(List<String> items, int max) {
    if (items == null) return List.of();
    Set<String> seen = new LinkedHashSet<>();
    List<String> out = new ArrayList<>();
    for (String s : items) {
      if (s == null) continue;
      String t = s.strip();
      if (t.isEmpty() || t.length() > 300 || !seen.add(t.toLowerCase())) continue;
      out.add(t);
      if (out.size() == max) break;
    }
    return out;
  }

  private MatchResultResponse toResponse(MatchResult r, boolean cached) {
    return new MatchResultResponse(
        r.getId(),
        r.getApplicationId(),
        r.getResumeId(),
        r.getScore(),
        readList(r.getMatchedKeywords()),
        readList(r.getMissingKeywords()),
        readList(r.getSuggestions()),
        r.getModel(),
        cached,
        r.getCreatedAt());
  }

  private List<String> readList(String jsonArray) {
    return jsonArray == null ? List.of() : json.readValue(jsonArray, STRINGS);
  }

  private static String sha256(String s) {
    try {
      return HexFormat.of()
          .formatHex(
              MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }
}
