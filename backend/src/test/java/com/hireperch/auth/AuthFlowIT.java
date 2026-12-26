package com.hireperch.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.hireperch.support.ApiClient;
import com.hireperch.support.IntegrationTest;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

@IntegrationTest
class AuthFlowIT {

  @Value("${local.server.port}")
  int port;

  ApiClient api;

  @BeforeEach
  void setUp() {
    api = ApiClient.anonymous(port);
  }

  @Test
  void registerLoginMeRefreshLogout() {
    String email = "user-" + UUID.randomUUID() + "@example.com";

    var register = post("/auth/register", Map.of("email", email, "password", "correct-horse"));
    assertThat(register.status()).isEqualTo(201);

    var login =
        post("/auth/login", Map.of("email", email.toUpperCase(), "password", "correct-horse"));
    assertThat(login.status()).isEqualTo(200);
    String access = (String) login.body().get("accessToken");
    String refresh = (String) login.body().get("refreshToken");

    var me = get("/me", access);
    assertThat(me.status()).isEqualTo(200);
    assertThat(me.body()).containsEntry("email", email);

    var rotated = post("/auth/refresh", Map.of("refreshToken", refresh));
    assertThat(rotated.status()).isEqualTo(200);
    String newRefresh = (String) rotated.body().get("refreshToken");
    assertThat(newRefresh).isNotEqualTo(refresh);

    // Reusing the old token is treated as theft: it fails and kills the new session too.
    assertThat(post("/auth/refresh", Map.of("refreshToken", refresh)).status()).isEqualTo(401);
    assertThat(post("/auth/refresh", Map.of("refreshToken", newRefresh)).status()).isEqualTo(401);
  }

  @Test
  void duplicateEmailIsConflict() {
    String email = "dup-" + UUID.randomUUID() + "@example.com";
    post("/auth/register", Map.of("email", email, "password", "correct-horse"));
    var again = post("/auth/register", Map.of("email", email, "password", "correct-horse"));
    assertThat(again.status()).isEqualTo(409);
    assertThat(again.body()).containsEntry("title", "Conflict");
  }

  @Test
  void wrongPasswordAndUnknownEmailLookTheSame() {
    String email = "pw-" + UUID.randomUUID() + "@example.com";
    post("/auth/register", Map.of("email", email, "password", "correct-horse"));
    var wrong = post("/auth/login", Map.of("email", email, "password", "nope-nope"));
    var unknown =
        post("/auth/login", Map.of("email", "ghost@example.com", "password", "nope-nope"));
    assertThat(wrong.status()).isEqualTo(401);
    assertThat(unknown.status()).isEqualTo(401);
    assertThat(wrong.body().get("detail")).isEqualTo(unknown.body().get("detail"));
  }

  @Test
  void validationErrorsListFields() {
    var res = post("/auth/register", Map.of("email", "not-an-email", "password", "short"));
    assertThat(res.status()).isEqualTo(400);
    assertThat(res.body()).containsKey("errors");
  }

  @Test
  void meRequiresToken() {
    assertThat(get("/me", null).status()).isEqualTo(401);
  }

  private ApiClient.Res<Map<String, Object>> post(String path, Object body) {
    return api.post(path, body);
  }

  private ApiClient.Res<Map<String, Object>> get(String path, String token) {
    return token == null ? api.get(path) : ApiClient.withToken(port, token).get(path);
  }
}
