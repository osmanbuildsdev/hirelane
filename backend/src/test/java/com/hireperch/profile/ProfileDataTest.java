package com.hireperch.profile;

import static org.assertj.core.api.Assertions.assertThat;

import com.hireperch.profile.ProfileData.Education;
import com.hireperch.profile.ProfileData.Experience;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProfileDataTest {

  static ProfileData sample() {
    List<Experience> exp = new ArrayList<>();
    exp.add(new Experience(" Acme ", "Backend Developer", "2022-01", "present", "Built APIs"));
    exp.add(new Experience(" ", "", null, null, "orphan"));
    exp.add(null);
    return new ProfileData(
        " Ada ",
        "Lovelace",
        "ada@example.com",
        "+90 555 000 00 00",
        "Street 1",
        "Istanbul",
        "Türkiye",
        "34000",
        "1990-01-01",
        "https://linkedin.com/in/ada",
        null,
        "",
        "Backend Developer",
        "Acme",
        75,
        "100k TRY",
        "1 month",
        true,
        "Turkish citizen",
        "Done",
        "x".repeat(4000),
        exp,
        List.of(new Education("ITU", "BSc", "Computer Engineering", "2014", "2018")),
        "de");
  }

  @Test
  void normalizesBlanksLimitsAndEmptyEntries() {
    ProfileData p = sample().normalized();
    assertThat(p.firstName()).isEqualTo("Ada");
    assertThat(p.portfolioUrl()).isNull();
    assertThat(p.yearsOfExperience()).isEqualTo(60);
    assertThat(p.summary()).hasSize(3000);
    assertThat(p.experience()).hasSize(1);
    assertThat(p.experience().getFirst().company()).isEqualTo("Acme");
    assertThat(p.answerLanguage()).as("only en or tr are kept").isNull();
  }

  @Test
  void theAiViewHasNoContactDetails() {
    var view = sample().normalized().forAi();
    String all = view.toString();
    assertThat(all)
        .doesNotContain("Ada", "Lovelace", "ada@example.com", "555", "Street 1", "34000")
        .doesNotContain("1990-01-01", "linkedin");
    assertThat(view.city()).isEqualTo("Istanbul");
    assertThat(view.workAuthorization()).isEqualTo("Turkish citizen");
    assertThat(view.isEmpty()).isFalse();
    assertThat(ProfileData.empty().forAi().isEmpty()).isTrue();
  }
}
