package com.hirelane.autofill;

import static org.assertj.core.api.Assertions.assertThat;

import com.hirelane.support.ApiClient;
import com.hirelane.support.FakeChatModel;
import com.hirelane.support.IntegrationTest;
import com.hirelane.support.TestPdfs;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

@IntegrationTest
@Import(AutofillFlowIT.FakeModelConfig.class)
@TestPropertySource(properties = {"hirelane.ai.provider=ollama", "hirelane.ai.timeout=5s"})
class AutofillFlowIT {

  @TestConfiguration(proxyBeanMethods = false)
  static class FakeModelConfig {
    @Bean
    FakeChatModel fakeChatModel() {
      return new FakeChatModel();
    }
  }

  @Value("${local.server.port}")
  int port;

  @Autowired FakeChatModel model;

  ApiClient api;
  String bankId;

  static final List<Map<String, Object>> QUESTIONS =
      List.of(
          Map.of("id", "why", "label", "Why do you want to work at Acme?", "type", "textarea"),
          Map.of(
              "id",
              "relocate",
              "label",
              "Are you willing to relocate?",
              "type",
              "select",
              "options",
              List.of("Yes", "No")));

  @BeforeEach
  void setUp() {
    api = ApiClient.newUser(port);
    api.upload("/resumes", TestPdfs.withText("Java developer", "Spring Boot, Kafka"), "cv.pdf");
    api.put(
        "/profile",
        Map.of(
            "firstName", "Ada",
            "email", "ada@example.com",
            "phone", "+90 555 123 45 67",
            "city", "Istanbul",
            "willingToRelocate", true));
    bankId =
        (String)
            api.post(
                    "/answers",
                    Map.of("question", "Why this company?", "answer", "I like product teams."))
                .body()
                .get("id");
    model.reply =
        """
        {"answers": [
          {"id": "why", "answer": "Acme builds payments with Kafka, which I use daily.",
           "confidence": "high", "usedBankRefs": ["B1"]},
          {"id": "relocate", "answer": "yes", "confidence": "high", "usedBankRefs": []}
        ]}
        """;
  }

  @Test
  void writesAnswersTailoredToTheSavedPosting() {
    api.post(
        "/capture",
        Map.of(
            "url", "https://jobs.example.com/acme/1?utm_source=x",
            "title", "Backend Engineer",
            "companyName", "Acme",
            "description", "We process payments with Java and Kafka."));

    var res =
        api.post(
            "/autofill/answers",
            Map.of(
                "job",
                Map.of("url", "https://jobs.example.com/acme/1", "description", "ignored"),
                "questions",
                QUESTIONS));

    assertThat(res.status()).isEqualTo(200);
    assertThat(res.body().get("applicationId")).isNotNull();
    @SuppressWarnings("unchecked")
    var answers = (List<Map<String, Object>>) res.body().get("answers");
    assertThat(answers.get(0))
        .containsEntry("confidence", "high")
        .containsEntry("usedAnswerIds", List.of(bankId));
    assertThat(answers.get(1)).containsEntry("answer", "Yes");

    // the saved posting is used, and contact details never reach the model
    assertThat(model.lastPrompt)
        .contains("We process payments", "I like product teams.", "Istanbul", "[B1]")
        .doesNotContain("ignored", "ada@example.com", "555 123", "\"Ada\"");
  }

  @Test
  void worksWithoutASavedApplication() {
    var res =
        api.post(
            "/autofill/answers",
            Map.of(
                "job",
                Map.of("companyName", "Acme", "description", "Payments team, Kafka."),
                "questions",
                QUESTIONS));
    assertThat(res.status()).isEqualTo(200);
    assertThat(res.body()).containsEntry("applicationId", null);
    assertThat(model.lastPrompt).contains("Payments team");
  }

  @Test
  void needsSomethingToAnswerFrom() {
    ApiClient fresh = ApiClient.newUser(port);
    var res = fresh.post("/autofill/answers", Map.of("questions", QUESTIONS));
    assertThat(res.status()).isEqualTo(400);
  }

  @Test
  void validatesTheRequest() {
    assertThat(api.post("/autofill/answers", Map.of("questions", List.of())).status())
        .isEqualTo(400);
  }

  @Test
  void cannotUseAnotherUsersApplication() {
    String appId =
        (String)
            api.post("/applications", Map.of("companyName", "Acme", "title", "Backend"))
                .body()
                .get("id");
    var res =
        ApiClient.newUser(port)
            .post("/autofill/answers", Map.of("applicationId", appId, "questions", QUESTIONS));
    assertThat(res.status()).isEqualTo(404);
  }

  @Test
  void importsAProfileDraftFromTheResume() {
    model.reply =
        """
        {"firstName": " Ada ", "currentTitle": "Java developer", "yearsOfExperience": 99,
         "experience": [{"company": "Acme", "title": "Developer"}, {"company": ""}]}
        """;
    var res = api.post("/profile/import", Map.of());
    assertThat(res.status()).isEqualTo(200);
    assertThat(res.body()).containsEntry("firstName", "Ada").containsEntry("yearsOfExperience", 60);
    assertThat((List<?>) res.body().get("experience")).hasSize(1);
    assertThat(model.lastPrompt).contains("Spring Boot");
    // a draft only: nothing was saved
    assertThat(api.get("/profile").body()).containsEntry("currentTitle", null);
  }
}
