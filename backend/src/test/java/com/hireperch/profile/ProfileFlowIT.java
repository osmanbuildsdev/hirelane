package com.hireperch.profile;

import static org.assertj.core.api.Assertions.assertThat;

import com.hireperch.support.ApiClient;
import com.hireperch.support.IntegrationTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

@IntegrationTest
class ProfileFlowIT {

  @Value("${local.server.port}")
  int port;

  ApiClient api;

  @BeforeEach
  void setUp() {
    api = ApiClient.newUser(port);
  }

  @Test
  void startsEmptyThenSavesAndReadsBack() {
    var empty = api.get("/profile");
    assertThat(empty.status()).isEqualTo(200);
    assertThat(empty.body())
        .containsEntry("firstName", null)
        .containsEntry("experience", List.of());

    var saved =
        api.put(
            "/profile",
            Map.of(
                "firstName",
                " Ada ",
                "phone",
                "+90 555",
                "willingToRelocate",
                true,
                "experience",
                List.of(Map.of("company", "Acme", "title", "Backend"))));
    assertThat(saved.status()).isEqualTo(200);
    assertThat(saved.body()).containsEntry("firstName", "Ada");

    var again = api.get("/profile").body();
    assertThat(again).containsEntry("phone", "+90 555").containsEntry("willingToRelocate", true);
    assertThat((List<?>) again.get("experience")).hasSize(1);

    // a PUT replaces the whole profile
    api.put("/profile", Map.of("lastName", "Lovelace"));
    assertThat(api.get("/profile").body())
        .containsEntry("firstName", null)
        .containsEntry("lastName", "Lovelace");
  }

  @Test
  void rejectsInvalidValues() {
    assertThat(api.put("/profile", Map.of("yearsOfExperience", -1)).status()).isEqualTo(400);
    assertThat(api.put("/profile", Map.of("summary", "x".repeat(3001))).status()).isEqualTo(400);
  }

  @Test
  void profilesAreIsolated() {
    api.put("/profile", Map.of("firstName", "Ada"));
    assertThat(ApiClient.newUser(port).get("/profile").body()).containsEntry("firstName", null);
  }

  @Test
  void answerBankCrud() {
    var created = api.post("/answers", Map.of("question", "Why us?", "answer", "I like it."));
    assertThat(created.status()).isEqualTo(201);
    String id = (String) created.body().get("id");

    var updated = api.put("/answers/" + id, Map.of("question", "Why us?", "answer", "Changed"));
    assertThat(updated.body()).containsEntry("answer", "Changed");
    assertThat(api.getList("/answers").body()).hasSize(1);

    ApiClient other = ApiClient.newUser(port);
    assertThat(other.getList("/answers").body()).isEmpty();
    assertThat(other.put("/answers/" + id, Map.of("question", "q", "answer", "a")).status())
        .isEqualTo(404);
    assertThat(other.delete("/answers/" + id).status()).isEqualTo(404);

    assertThat(api.post("/answers", Map.of("question", " ", "answer", "a")).status())
        .isEqualTo(400);
    assertThat(api.delete("/answers/" + id).status()).isEqualTo(204);
    assertThat(api.getList("/answers").body()).isEmpty();
  }
}
