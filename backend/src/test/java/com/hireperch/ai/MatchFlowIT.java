package com.hireperch.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.hireperch.support.ApiClient;
import com.hireperch.support.FakeChatModel;
import com.hireperch.support.IntegrationTest;
import com.hireperch.support.TestPdfs;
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
@Import(MatchFlowIT.FakeModelConfig.class)
@TestPropertySource(properties = {"hireperch.ai.provider=ollama", "hireperch.ai.timeout=5s"})
class MatchFlowIT {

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
  String appId;

  @BeforeEach
  void setUp() {
    model.reply =
        """
        {"score": 78, "matchedKeywords": ["Java", "Spring Boot"], "missingKeywords": ["Kafka"],
         "suggestions": ["Mention the Kafka consumer you built, if you did."]}
        """;
    api = ApiClient.newUser(port);
    api.upload(
        "/resumes",
        TestPdfs.withText("Java developer", "Spring Boot, PostgreSQL, Docker"),
        "cv.pdf");
    appId =
        (String)
            api.post(
                    "/applications",
                    Map.of(
                        "companyName", "Acme",
                        "title", "Backend",
                        "description", "We need Java, Spring Boot and Kafka experience."))
                .body()
                .get("id");
  }

  @Test
  void matchesThenServesTheCachedResult() {
    int before = model.calls.get();
    var first = api.post("/applications/" + appId + "/match", Map.of());
    assertThat(first.status()).isEqualTo(200);
    assertThat(first.body())
        .containsEntry("score", 78)
        .containsEntry("cached", false)
        .containsEntry("model", "ollama:llama3.1:8b");
    assertThat(model.lastPrompt).contains("Kafka").contains("Spring Boot");

    var second = api.post("/applications/" + appId + "/match", Map.of());
    assertThat(second.body())
        .containsEntry("cached", true)
        .containsEntry("id", first.body().get("id"));
    assertThat(model.calls.get() - before).isEqualTo(1);

    assertThat(api.get("/applications/" + appId + "/match/latest").body())
        .containsEntry("score", 78);

    // a changed posting is a new input, so the model runs again
    api.patch("/applications/" + appId, Map.of("description", "Now we also want Kubernetes."));
    assertThat(api.post("/applications/" + appId + "/match", Map.of()).body())
        .containsEntry("cached", false);
  }

  @Test
  void needsADescription() {
    String bare =
        (String)
            api.post("/applications", Map.of("companyName", "B", "title", "C")).body().get("id");
    assertThat(api.post("/applications/" + bare + "/match", Map.of()).status()).isEqualTo(400);
    assertThat(api.get("/applications/" + bare + "/match/latest").status()).isEqualTo(204);
  }

  @Test
  void modelFailureIsAClearErrorNotACrash() {
    model.reply = null;
    var res = api.post("/applications/" + appId + "/match", Map.of("force", true));
    assertThat(res.status()).isEqualTo(503);
    assertThat(res.body()).containsEntry("title", "AI provider did not respond");
  }

  @Test
  void statusReportsTheProvider() {
    assertThat(api.get("/ai/status").body())
        .containsEntry("enabled", true)
        .containsEntry("local", true);
  }

  @Test
  void otherUsersCannotMatchMyApplication() {
    ApiClient other = ApiClient.newUser(port);
    assertThat(other.post("/applications/" + appId + "/match", Map.of()).status()).isEqualTo(404);
    assertThat(other.get("/applications/" + appId + "/match/latest").status()).isEqualTo(404);
  }
}
