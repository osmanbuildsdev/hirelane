package com.hireperch.autofill;

import com.hireperch.ai.AiClient;
import com.hireperch.ai.AiStatusService;
import com.hireperch.ai.KeywordExtractor;
import com.hireperch.application.ApplicationService;
import com.hireperch.application.dto.ApplicationResponse;
import com.hireperch.autofill.dto.AutofillRequest;
import com.hireperch.autofill.dto.AutofillRequest.Question;
import com.hireperch.autofill.dto.AutofillResponse;
import com.hireperch.autofill.dto.AutofillResponse.Answer;
import com.hireperch.autofill.dto.OneAnswer;
import com.hireperch.capture.JobUrls;
import com.hireperch.common.BadRequestException;
import com.hireperch.common.ServiceUnavailableException;
import com.hireperch.profile.BankAnswerService;
import com.hireperch.profile.ProfileData;
import com.hireperch.profile.ProfileService;
import com.hireperch.profile.dto.BankAnswerResponse;
import com.hireperch.resume.ResumeService;
import java.time.Duration;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Writes answers to open application questions, tailored to one posting, from the user's profile,
 * résumé and answer bank. Each question gets its own short model call: small local models answer
 * one focused question far better than a whole form at once. Inputs are read in short transactions;
 * the model runs outside them.
 */
@Service
public class AutofillService {

  /** Length cap for a free-text field that declares no maxlength. */
  static final int DEFAULT_MAX_LENGTH = 2000;

  /** Short answers are facts (a date, a number); a made-up fact is removed, not just flagged. */
  static final int FACT_LENGTH = 60;

  /** Time for one form. Questions still waiting when it runs out are left for the user. */
  static final Duration BUDGET = Duration.ofSeconds(150);

  /**
   * Questions only the user can answer truthfully. "How did you hear about us" has no source to
   * draw from, and work authorization, visa and sponsorship answers are legal statements: a wrong
   * one can cost the job or worse.
   */
  static final Pattern LEFT_TO_USER =
      Pattern.compile(
          "hear(d)? about|how did you (find|learn|come across)|who referred|referr(al|ed)"
              + "|nereden (duy|öğren|ogren)|nasıl (duy|öğren)|nasil (duy|ogren)|referans"
              + "|authori[sz]ed to work|work authori[sz]ation|sponsor|\\bvisa\\b|work permit"
              + "|right to work|çalışma izni|calisma izni|\\bvize",
          Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

  private static final Pattern TR_LETTERS = Pattern.compile("[çğıöşüÇĞİÖŞÜ]");
  private static final Pattern TR_WORDS =
      Pattern.compile(
          "\\b(ve|bir|neden|nedir|nasil|misin|musun|misiniz|musunuz|icin|hakkinda|lutfen|hangi|kac)\\b",
          Pattern.CASE_INSENSITIVE);
  private static final Pattern NUMBER = Pattern.compile("\\d+");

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
      @Value("classpath:prompts/answer.st") Resource template) {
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

  /**
   * Everything every question of one form is answered from.
   *
   * @param candidateSources profile, résumé and bank: what the candidate has actually done
   */
  record Context(
      Map<String, Object> params,
      Map<String, UUID> refs,
      String sources,
      Set<String> known,
      String company,
      String candidateSources,
      List<String> bankAnswers) {}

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

    ProfileData full = profiles.get(userId);
    var profile = full.forAi();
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
    String sources = String.join("\n", profileText, resumeText, bankText, jobText);
    var ctx =
        new Context(
            params,
            refs,
            sources,
            keywords.extract(sources),
            company,
            String.join("\n", profileText, resumeText, bankText),
            answers.stream().map(BankAnswerResponse::answer).toList());

    long deadline = System.nanoTime() + BUDGET.toNanos();
    List<Answer> out = new ArrayList<>();
    boolean anyAnswered = false;
    for (Question q : req.questions()) {
      if (leftToUser(q.label()) || System.nanoTime() > deadline) {
        out.add(empty(q));
        continue;
      }
      try {
        out.add(answerOne(ctx, q, languageFor(q.label(), full.answerLanguage())));
        anyAnswered = true;
      } catch (ServiceUnavailableException e) {
        // The model is down: say so, unless some answers already came back.
        if (!anyAnswered) throw e;
        out.add(empty(q));
      }
    }
    return new AutofillResponse(app == null ? null : app.id(), status.modelId(), out);
  }

  private Answer answerOne(Context ctx, Question q, String language) {
    Map<String, Object> params = new HashMap<>(ctx.params());
    params.put("question", oneLine(q.label()));
    params.put("language", language);
    params.put("constraint", constraintFor(q));
    OneAnswer raw = ai.call("autofill", template, params, OneAnswer.class);
    String fix = raw == null ? null : correction(raw.answer(), language, ctx, q);
    if (fix != null) {
      // Small models drift: wrong language, a copied bank answer, or the target company named as
      // a past employer. Ask once more with the problem spelled out.
      params.put("constraint", constraintFor(q) + "\n" + fix);
      raw = ai.call("autofill", template, params, OneAnswer.class);
    }
    Answer a = clean(q, raw, ctx.refs(), ctx.known(), ctx.sources(), keywords::extract);
    boolean stillWrong =
        !a.answer().isEmpty()
            && (wrongLanguage(a.answer(), language)
                || claimsPastWork(a.answer(), ctx.company(), ctx.candidateSources()));
    return stillWrong ? new Answer(a.id(), a.answer(), "low", a.usedAnswerIds()) : a;
  }

  /** What to tell the model when its first answer needs another try, or null when it is fine. */
  private static String correction(String answer, String language, Context ctx, Question q) {
    if (answer == null || answer.isBlank()) return null;
    if (wrongLanguage(answer, language)) {
      return "The answer MUST be written in "
          + language
          + ". Translate the facts if the sources use another language.";
    }
    if (claimsPastWork(answer, ctx.company(), ctx.candidateSources())) {
      return "The candidate has NEVER worked at "
          + ctx.company()
          + ". Describe only work done at employers named in the CANDIDATE PROFILE or RESUME.";
    }
    boolean open = q.options() == null || q.options().isEmpty();
    if (open && copiesBank(answer, ctx.bankAnswers())) {
      return "Do not copy the answer bank text. Rewrite it for "
          + (ctx.company() == null ? "this role" : ctx.company())
          + " and connect it to one thing the JOB POSTING asks for.";
    }
    return null;
  }

  /**
   * The answer presents the company being applied to as a place the candidate worked, e.g. "At
   * Northwind Labs, I led..." or "I built ... at Northwind Labs", while no profile, résumé or bank
   * entry mentions that company.
   */
  static boolean claimsPastWork(String answer, String company, String candidateSources) {
    if (answer == null || company == null || company.isBlank()) return false;
    String c = Pattern.quote(company.strip());
    if (Pattern.compile(c, Pattern.CASE_INSENSITIVE).matcher(candidateSources).find()) return false;
    Pattern atCompanyI =
        Pattern.compile(
            "(^|[.!?]\\s+)(at|for|with)\\s+" + c + "\\s*,?\\s+(I|we)\\b", Pattern.CASE_INSENSITIVE);
    Pattern iDidAtCompany =
        Pattern.compile(
            "\\b(I|we)\\s+(led|built|worked|developed|implemented|designed|created|shipped|made|ran|"
                + "managed|maintained|wrote|delivered)\\b[^.!?]{0,80}\\b(at|for)\\s+"
                + c,
            Pattern.CASE_INSENSITIVE);
    return atCompanyI.matcher(answer).find() || iDidAtCompany.matcher(answer).find();
  }

  /** The answer is one of the bank answers, word for word apart from spacing and case. */
  static boolean copiesBank(String answer, List<String> bankAnswers) {
    String a = answer.replaceAll("\\s+", " ").strip().toLowerCase(Locale.ROOT);
    return bankAnswers.stream()
        .map(b -> b.replaceAll("\\s+", " ").strip().toLowerCase(Locale.ROOT))
        .anyMatch(b -> b.equals(a));
  }

  private ApplicationResponse findApplication(UUID userId, AutofillRequest req) {
    if (req.applicationId() != null) return applications.get(userId, req.applicationId());
    if (req.job() == null || req.job().url() == null || req.job().url().isBlank()) return null;
    return applications.findByJobUrl(userId, JobUrls.normalize(req.job().url())).orElse(null);
  }

  static boolean leftToUser(String label) {
    return label != null && LEFT_TO_USER.matcher(label).find();
  }

  /**
   * @param preference the profile's answer language: "en", "tr", or null to follow the question
   */
  static String languageFor(String question, String preference) {
    if ("tr".equals(preference)) return "Turkish";
    if ("en".equals(preference)) return "English";
    String q = question == null ? "" : question;
    return TR_LETTERS.matcher(q).find() || TR_WORDS.matcher(q).find() ? "Turkish" : "English";
  }

  /** An English answer full of Turkish letters went the wrong way. */
  static boolean wrongLanguage(String answer, String language) {
    if (answer == null || !"English".equals(language)) return false;
    Matcher m = TR_LETTERS.matcher(answer);
    int n = 0;
    while (m.find()) n++;
    return n >= 3;
  }

  static String constraintFor(Question q) {
    if (q.options() != null && !q.options().isEmpty()) {
      return "Choose exactly one of these options and copy it verbatim: "
          + String.join(
              " | ",
              q.options().stream().filter(Objects::nonNull).map(AutofillService::oneLine).toList());
    }
    if (q.maxLength() != null && q.maxLength() < 200) {
      return "At most " + q.maxLength() + " characters.";
    }
    boolean longField = "textarea".equals(q.type());
    String length = longField ? "Two to four sentences." : "One short line.";
    return q.maxLength() == null ? length : length + " At most " + q.maxLength() + " characters.";
  }

  /**
   * Never trust model output blindly: options kept to the allowed values, lengths capped, unknown
   * bank refs dropped. An answer naming a technology or a number found in no source is marked low
   * confidence, and a short factual answer with a made-up number is removed.
   */
  static Answer clean(
      Question q,
      OneAnswer raw,
      Map<String, UUID> refs,
      Set<String> knownKeywords,
      String sources,
      Function<String, Set<String>> extractKeywords) {
    String text = raw == null || raw.answer() == null ? "" : raw.answer().strip();
    String confidence = raw == null ? "low" : normalizeConfidence(raw.confidence());

    if (q.options() != null && !q.options().isEmpty()) {
      text = matchOption(text, q.options());
    } else {
      text = clip(text, q.maxLength() != null ? q.maxLength() : DEFAULT_MAX_LENGTH);
      if (!text.isEmpty()) {
        Set<String> unsupported = new HashSet<>(extractKeywords.apply(text));
        unsupported.removeAll(knownKeywords);
        if (!unsupported.isEmpty()) confidence = "low";
        if (hasUnknownNumber(text, sources + "\n" + q.label())) {
          if (text.length() <= FACT_LENGTH) text = "";
          else confidence = "low";
        }
      }
    }
    if (text.isEmpty()) confidence = "low";

    List<UUID> used =
        raw == null || raw.usedBankRefs() == null
            ? List.of()
            : raw.usedBankRefs().stream()
                .filter(Objects::nonNull)
                .map(r -> refs.get(r.strip().toUpperCase(Locale.ROOT)))
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    return new Answer(q.id(), text, confidence, used);
  }

  static boolean hasUnknownNumber(String text, String sources) {
    Set<String> known = new HashSet<>();
    Matcher s = NUMBER.matcher(sources);
    while (s.find()) known.add(s.group());
    Matcher m = NUMBER.matcher(text);
    while (m.find()) {
      if (!known.contains(m.group())) return true;
    }
    return false;
  }

  private static Answer empty(Question q) {
    return new Answer(q.id(), "", "low", List.of());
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
