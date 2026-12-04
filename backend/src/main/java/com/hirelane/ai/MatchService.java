package com.hirelane.ai;

import com.hirelane.ai.dto.MatchResponse;
import com.hirelane.ai.dto.MatchResultResponse;
import com.hirelane.application.ApplicationService;
import com.hirelane.common.BadRequestException;
import com.hirelane.common.ServiceUnavailableException;
import com.hirelane.resume.ResumeService;
import com.hirelane.user.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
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

  private static final Logger log = LoggerFactory.getLogger(MatchService.class);
  private static final int ATTEMPTS = 2;
  private static final TypeReference<List<String>> STRINGS = new TypeReference<>() {};

  private final ApplicationService applications;
  private final ResumeService resumes;
  private final UserRepository users;
  private final MatchResultRepository results;
  private final KeywordExtractor keywords;
  private final AiProperties props;
  private final AiStatusService status;
  private final ObjectProvider<ChatModel> chatModel;
  private final ExecutorService executor;
  private final JsonMapper json;
  private final Resource promptTemplate;

  public MatchService(
      ApplicationService applications,
      ResumeService resumes,
      UserRepository users,
      MatchResultRepository results,
      KeywordExtractor keywords,
      AiProperties props,
      AiStatusService status,
      ObjectProvider<ChatModel> chatModel,
      ExecutorService aiExecutor,
      JsonMapper json,
      @Value("classpath:prompts/match.st") Resource promptTemplate) {
    this.applications = applications;
    this.resumes = resumes;
    this.users = users;
    this.results = results;
    this.keywords = keywords;
    this.props = props;
    this.status = status;
    this.chatModel = chatModel;
    this.executor = aiExecutor;
    this.json = json;
    this.promptTemplate = promptTemplate;
  }

  public MatchResultResponse match(
      UUID userId, UUID applicationId, UUID requestedResumeId, boolean force) {
    ChatModel model = chatModel.getIfAvailable();
    if (!props.enabled() || model == null) {
      throw new ServiceUnavailableException(
          "AI is turned off",
          "Set HIRELANE_AI_PROVIDER to ollama, google-genai or openai to enable matching.");
    }

    var app = applications.loadOwned(userId, applicationId);
    UUID resumeId = requestedResumeId != null ? requestedResumeId : app.getResumeId();
    if (resumeId == null) resumeId = resumes.defaultResumeId(userId);
    if (resumeId == null) throw new BadRequestException("Upload a résumé first");
    var resume = resumes.load(userId, resumeId);

    String resumeText = truncate(resume.getExtractedText());
    String jobText = truncate(app.getDescription());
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
    MatchResponse raw = callModel(model, resumeText, jobText, postingKeywords, language);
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
      ChatModel model, String resume, String job, Set<String> postingKeywords, String language) {
    Map<String, Object> params =
        Map.of(
            "resume", resume,
            "job", job,
            "postingKeywords",
                postingKeywords.isEmpty() ? "none" : String.join(", ", postingKeywords),
            "language", language);
    Exception last = null;
    for (int attempt = 1; attempt <= ATTEMPTS; attempt++) {
      Future<MatchResponse> call =
          executor.submit(() ->
              ChatClient.create(model)
                  .prompt()
                  .user(u -> u.text(promptTemplate).params(params))
                  .call()
                  .entity(MatchResponse.class));
      try {
        MatchResponse r = call.get(props.timeout().toMillis(), TimeUnit.MILLISECONDS);
        if (r != null) return r;
      } catch (TimeoutException e) {
        call.cancel(true);
        last = e;
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new ServiceUnavailableException("AI request interrupted", "Try again.");
      } catch (Exception e) {
        last = e;
      }
      log.warn(
          "AI match attempt {} failed: {}",
          attempt,
          last == null ? "empty response" : last.toString());
    }
    throw new ServiceUnavailableException(
        "AI provider did not respond",
        last instanceof TimeoutException
            ? "The model took longer than "
                + props.timeout().toSeconds()
                + " seconds. Try again or use a smaller model."
            : "The AI provider returned an error. Check that it is running and configured.");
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
    List<String> suggestions = clean(r.suggestions(), 3);
    return new MatchResponse(score, matched, missing, suggestions);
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

  private String truncate(String s) {
    if (s == null) return "";
    String t = s.strip();
    return t.length() > props.maxInputChars() ? t.substring(0, props.maxInputChars()) : t;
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
