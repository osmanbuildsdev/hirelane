package com.hireperch.autofill;

import static org.assertj.core.api.Assertions.assertThat;

import com.hireperch.support.ApiClient;
import com.hireperch.support.FakeChatModel;
import com.hireperch.support.IntegrationTest;
import com.hireperch.support.TestPdfs;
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
@TestPropertySource(properties = {"hireperch.ai.provider=ollama", "hireperch.ai.timeout=5s"})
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
    model.reply = null;
    model.prompts.clear();
    // One call per question: answer by what the prompt asks.
    model.replyFor =
        prompt ->
            prompt.contains("QUESTION: Are you willing to relocate?")
                ? """
                {"answer": "yes", "confidence": "high", "usedBankRefs": []}
                """
                : """
                {"answer": "Acme builds payments with Kafka, which I use daily.",
                 "confidence": "high", "usedBankRefs": ["B1"]}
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

    // one call per question; the saved posting is used; contact details never reach the model
    assertThat(model.prompts).hasSize(2);
    assertThat(model.prompts.getFirst())
        .contains("We process payments", "I like product teams.", "Istanbul", "[B1]")
        .contains("QUESTION: Why do you want to work at Acme?", "WRITE THE ANSWER IN: English")
        .doesNotContain("ignored", "ada@example.com", "555 123", "\"Ada\"");
  }

  @Test
  void leavesSourceAndLegalQuestionsToTheUserWithoutAskingTheModel() {
    var res =
        api.post(
            "/autofill/answers",
            Map.of(
                "job",
                Map.of("companyName", "Acme", "description", "Payments team, Kafka."),
                "questions",
                List.of(
                    Map.of("id", "hear", "label", "How did you hear about Acme?"),
                    Map.of(
                        "id",
                        "auth",
                        "label",
                        "Are you legally authorized to work in the United States without sponsorship?",
                        "type",
                        "radio",
                        "options",
                        List.of("Yes", "No")))));
    assertThat(res.status()).isEqualTo(200);
    @SuppressWarnings("unchecked")
    var answers = (List<Map<String, Object>>) res.body().get("answers");
    assertThat(answers).allSatisfy(a -> assertThat(a).containsEntry("answer", ""));
    assertThat(model.prompts).isEmpty();
  }

  @Test
  void answersInTheLanguageTheProfileAsksFor() {
    api.put("/profile", Map.of("city", "Istanbul", "answerLanguage", "tr"));
    api.post(
        "/autofill/answers",
        Map.of(
            "questions", List.of(Map.of("id", "why", "label", "Why do you want to work here?"))));
    assertThat(model.lastPrompt).contains("WRITE THE ANSWER IN: Turkish");
    assertThat(api.put("/profile", Map.of("answerLanguage", "de")).status()).isEqualTo(400);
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
    model.replyFor = null;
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
