package com.hireperch.profile;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Objects;

/**
 * Everything the browser extension fills application forms with. Stored as one JSON document per
 * user, so adding a field needs no migration. All fields are optional.
 *
 * <p>{@code answerLanguage} is a setting, not a detail: "en" or "tr" makes AI answers use that
 * language; null follows the language of each question.
 */
public record ProfileData(
    @Size(max = 100) String firstName,
    @Size(max = 100) String lastName,
    @Size(max = 320) String email,
    @Size(max = 40) String phone,
    @Size(max = 300) String address,
    @Size(max = 100) String city,
    @Size(max = 100) String country,
    @Size(max = 20) String postalCode,
    @Size(max = 20) String birthDate,
    @Size(max = 500) String linkedinUrl,
    @Size(max = 500) String githubUrl,
    @Size(max = 500) String portfolioUrl,
    @Size(max = 200) String currentTitle,
    @Size(max = 200) String currentCompany,
    @Min(0) @Max(60) Integer yearsOfExperience,
    @Size(max = 100) String salaryExpectation,
    @Size(max = 100) String noticePeriod,
    Boolean willingToRelocate,
    @Size(max = 300) String workAuthorization,
    @Size(max = 100) String militaryStatus,
    @Size(max = 3000) String summary,
    @Valid @Size(max = 20) List<Experience> experience,
    @Valid @Size(max = 10) List<Education> education,
    @Pattern(regexp = "en|tr", message = "must be 'en' or 'tr'") String answerLanguage) {

  public record Experience(
      @Size(max = 200) String company,
      @Size(max = 200) String title,
      @Size(max = 20) String start,
      @Size(max = 20) String end,
      @Size(max = 2000) String description) {}

  public record Education(
      @Size(max = 200) String school,
      @Size(max = 200) String degree,
      @Size(max = 200) String field,
      @Size(max = 20) String start,
      @Size(max = 20) String end) {}

  public static ProfileData empty() {
    return new ProfileData(
        null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
        null, null, null, null, null, null, List.of(), List.of(), null);
  }

  /**
   * Trims every value, turns blanks into null, cuts values to their limits (model output may be
   * longer) and drops empty list entries.
   */
  public ProfileData normalized() {
    return new ProfileData(
        s(firstName, 100),
        s(lastName, 100),
        s(email, 320),
        s(phone, 40),
        s(address, 300),
        s(city, 100),
        s(country, 100),
        s(postalCode, 20),
        s(birthDate, 20),
        s(linkedinUrl, 500),
        s(githubUrl, 500),
        s(portfolioUrl, 500),
        s(currentTitle, 200),
        s(currentCompany, 200),
        yearsOfExperience == null ? null : Math.max(0, Math.min(60, yearsOfExperience)),
        s(salaryExpectation, 100),
        s(noticePeriod, 100),
        willingToRelocate,
        s(workAuthorization, 300),
        s(militaryStatus, 100),
        s(summary, 3000),
        experience == null
            ? List.of()
            : experience.stream()
                .filter(Objects::nonNull)
                .map(e ->
                    new Experience(
                        s(e.company(), 200),
                        s(e.title(), 200),
                        s(e.start(), 20),
                        s(e.end(), 20),
                        s(e.description(), 2000)))
                .filter(e -> e.company() != null || e.title() != null)
                .limit(20)
                .toList(),
        education == null
            ? List.of()
            : education.stream()
                .filter(Objects::nonNull)
                .map(e ->
                    new Education(
                        s(e.school(), 200),
                        s(e.degree(), 200),
                        s(e.field(), 200),
                        s(e.start(), 20),
                        s(e.end(), 20)))
                .filter(e -> e.school() != null)
                .limit(10)
                .toList(),
        "en".equals(answerLanguage) || "tr".equals(answerLanguage) ? answerLanguage : null);
  }

  /**
   * The part of the profile an AI provider may see when writing answers. Names, contact details,
   * address, birth date and links are left out: the model writes in the first person and never
   * needs them, and a cloud provider should not receive them.
   */
  public AiView forAi() {
    return new AiView(
        city,
        country,
        currentTitle,
        currentCompany,
        yearsOfExperience,
        salaryExpectation,
        noticePeriod,
        willingToRelocate,
        workAuthorization,
        militaryStatus,
        summary,
        experience,
        education);
  }

  public record AiView(
      String city,
      String country,
      String currentTitle,
      String currentCompany,
      Integer yearsOfExperience,
      String salaryExpectation,
      String noticePeriod,
      Boolean willingToRelocate,
      String workAuthorization,
      String militaryStatus,
      String summary,
      List<Experience> experience,
      List<Education> education) {

    public boolean isEmpty() {
      return currentTitle == null
          && summary == null
          && yearsOfExperience == null
          && (experience == null || experience.isEmpty())
          && (education == null || education.isEmpty());
    }
  }

  private static String s(String v, int max) {
    if (v == null) return null;
    String t = v.strip();
    if (t.isEmpty()) return null;
    return t.length() > max ? t.substring(0, max).strip() : t;
  }
}
