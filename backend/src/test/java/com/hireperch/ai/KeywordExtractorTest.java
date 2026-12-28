package com.hireperch.ai;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class KeywordExtractorTest {

  final KeywordExtractor extractor = new KeywordExtractor();

  @Test
  void findsCanonicalNamesAndAliases() {
    var found =
        extractor.extract(
            "We use Java 21, Spring Boot, Postgres and k8s. Nice to have: React.js, CI/CD, Node.js.");
    assertThat(found)
        .contains("Java", "Spring Boot", "PostgreSQL", "Kubernetes", "React", "CI/CD", "Node.js")
        .doesNotContain("JavaScript", "Spring", "React Native");
  }

  @Test
  void avoidsCommonFalsePositives() {
    assertThat(extractor.extract("JavaScript and TypeScript"))
        .contains("JavaScript", "TypeScript")
        .doesNotContain("Java");
    assertThat(extractor.extract("We go to the office on Mondays, GitHub is used"))
        .doesNotContain("Go", "Git");
    assertThat(extractor.extract("C# and C++ experience")).contains("C#", "C++");
  }

  @Test
  void emptyInput() {
    assertThat(extractor.extract(null)).isEmpty();
    assertThat(extractor.extract("  ")).isEmpty();
  }
}
