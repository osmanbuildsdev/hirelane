package com.hireperch.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.hireperch.ai.dto.MatchResponse;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MatchSanitizeTest {

  @Test
  void clampsScoreDedupesAndCaps() {
    var raw =
        new MatchResponse(
            140,
            List.of("Java", "java", " Spring ", ""),
            null,
            List.of("one", "two", "three", "four"));
    var clean = MatchService.sanitize(raw, Set.of(), Set.of());
    assertThat(clean.score()).isEqualTo(100);
    assertThat(clean.matchedKeywords()).containsExactly("Java", "Spring");
    assertThat(clean.missingKeywords()).isEmpty();
    assertThat(clean.suggestions()).hasSize(3);
  }

  @Test
  void dropsMissingSkillsThatAreMatchedOrInTheResume() {
    var raw =
        new MatchResponse(
            70,
            List.of("Java", "Spring Boot"),
            List.of("Spring", "Kafka", "REST"),
            List.of(
                "Consider adding 'Spring' to highlight your experience.",
                "Mention the \"Kafka\" consumers you built.",
                "Show the REST APIs you designed."));
    var clean = MatchService.sanitize(raw, Set.of(), Set.of("Java", "Kafka"));
    assertThat(clean.missingKeywords()).containsExactly("REST");
    assertThat(clean.suggestions()).containsExactly("Show the REST APIs you designed.");
  }

  @Test
  void fallsBackToParserWhenModelListsAreEmpty() {
    var posting = new LinkedHashSet<>(Arrays.asList("Java", "Kafka", "Docker"));
    var resume = Set.of("Java", "Docker");
    var clean =
        MatchService.sanitize(new MatchResponse(-5, List.of(), List.of(), null), posting, resume);
    assertThat(clean.score()).isZero();
    assertThat(clean.matchedKeywords()).containsExactly("Java", "Docker");
    assertThat(clean.missingKeywords()).containsExactly("Kafka");
    assertThat(clean.suggestions()).isEmpty();
  }
}
