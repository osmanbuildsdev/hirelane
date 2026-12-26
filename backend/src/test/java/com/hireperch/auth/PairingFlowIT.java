package com.hireperch.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.hireperch.support.ApiClient;
import com.hireperch.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

@IntegrationTest
class PairingFlowIT {

  @Value("${local.server.port}")
  int port;

  @Test
  void aCodeSignsTheExtensionInOnce() {
    ApiClient web = ApiClient.newUser(port);
    String email = (String) web.get("/me").body().get("email");

    var created = web.post("/extension/pairing-codes", Map.of());
    assertThat(created.status()).isEqualTo(201);
    String code = (String) created.body().get("code");
    assertThat(code).matches("\\d{6}");
    assertThat(created.body().get("expiresAt")).isNotNull();

    ApiClient anon = ApiClient.anonymous(port);
    var paired =
        anon.post(
            "/extension/pair", Map.of("code", code.substring(0, 3) + " " + code.substring(3)));
    assertThat(paired.status()).isEqualTo(200);
    assertThat(paired.body()).containsEntry("email", email).containsKey("refreshToken");

    // the tokens work like any session
    ApiClient extension = ApiClient.withToken(port, (String) paired.body().get("accessToken"));
    assertThat(extension.get("/me").body()).containsEntry("email", email);
    assertThat(
            anon.post("/auth/refresh", Map.of("refreshToken", paired.body().get("refreshToken")))
                .status())
        .isEqualTo(200);

    // a code works once
    assertThat(anon.post("/extension/pair", Map.of("code", code)).status()).isEqualTo(401);
  }

  @Test
  void aNewCodeReplacesTheOldOne() {
    ApiClient web = ApiClient.newUser(port);
    String first = (String) web.post("/extension/pairing-codes", Map.of()).body().get("code");
    String second = (String) web.post("/extension/pairing-codes", Map.of()).body().get("code");
    ApiClient anon = ApiClient.anonymous(port);
    if (!first.equals(second)) {
      assertThat(anon.post("/extension/pair", Map.of("code", first)).status()).isEqualTo(401);
    }
    assertThat(anon.post("/extension/pair", Map.of("code", second)).status()).isEqualTo(200);
  }

  @Test
  void rejectsWrongCodesAndNeedsASignedInUserToCreateOne() {
    ApiClient anon = ApiClient.anonymous(port);
    var wrong = anon.post("/extension/pair", Map.of("code", "000000"));
    assertThat(wrong.status()).isEqualTo(401);
    assertThat(anon.post("/extension/pair", Map.of("code", "12")).status()).isEqualTo(401);
    assertThat(anon.post("/extension/pair", Map.of()).status()).isEqualTo(400);
    assertThat(anon.post("/extension/pairing-codes", Map.of()).status()).isEqualTo(401);
  }
}
