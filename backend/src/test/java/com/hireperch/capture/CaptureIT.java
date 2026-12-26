package com.hireperch.capture;

import static org.assertj.core.api.Assertions.assertThat;

import com.hireperch.support.ApiClient;
import com.hireperch.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

@IntegrationTest
class CaptureIT {

  @Value("${local.server.port}")
  int port;

  @Test
  void createsASavedApplicationOnceAndInfersTheSource() {
    ApiClient api = ApiClient.newUser(port);
    Map<String, Object> job =
        Map.of(
            "url", "https://www.linkedin.com/jobs/view/4012345/?trk=public_jobs",
            "title", "Backend Engineer",
            "companyName", "Kestrel Pay",
            "location", "Istanbul",
            "description", "Java, Spring Boot");

    var first = api.post("/capture", job);
    assertThat(first.status()).isEqualTo(201);
    assertThat(first.body()).containsEntry("created", true);
    @SuppressWarnings("unchecked")
    var app = (Map<String, Object>) first.body().get("application");
    assertThat(app)
        .containsEntry("status", "SAVED")
        .containsEntry("source", "LINKEDIN")
        .containsEntry("jobUrl", "https://www.linkedin.com/jobs/view/4012345");

    // same posting with different tracking params: no duplicate
    var again =
        api.post(
            "/capture",
            Map.of(
                "url",
                "https://www.linkedin.com/jobs/view/4012345?refId=zzz",
                "title",
                "Backend Engineer",
                "companyName",
                "Kestrel Pay"));
    assertThat(again.status()).isEqualTo(200);
    assertThat(again.body()).containsEntry("created", false);
    assertThat(api.getList("/applications/board").body()).hasSize(1);

    var events = api.getList("/applications/" + app.get("id") + "/events").body();
    assertThat(events)
        .singleElement()
        .satisfies(e -> assertThat(e).containsEntry("type", "CREATED"));
  }

  /** Regression: the extension popup sends an Origin header that the CORS filter must accept. */
  @Test
  void acceptsRequestsFromTheBrowserExtension() {
    var http =
        org.springframework.web.client.RestClient.builder()
            .baseUrl("http://localhost:" + port + "/api/v1")
            .defaultStatusHandler(s -> true, (req, res) -> {})
            .build();
    ApiClient.newUser(port); // make sure registration works
    var res =
        http.post()
            .uri("/auth/login")
            .header("Origin", "chrome-extension://abcdefghijklmnopabcdefghijklmnop")
            .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
            .body(Map.of("email", "nobody@example.com", "password", "wrong-password"))
            .retrieve()
            .toBodilessEntity();
    // 401 from the login itself, not 403 from the CORS filter
    assertThat(res.getStatusCode().value()).isEqualTo(401);
    assertThat(res.getHeaders().getAccessControlAllowOrigin())
        .isEqualTo("chrome-extension://abcdefghijklmnopabcdefghijklmnop");

    var evil =
        http.post()
            .uri("/auth/login")
            .header("Origin", "https://evil.example")
            .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
            .body(Map.of("email", "a@b.c", "password", "x"))
            .retrieve()
            .toBodilessEntity();
    assertThat(evil.getStatusCode().value()).isEqualTo(403);
  }

  @Test
  void requiresLoginAndValidInput() {
    assertThat(
            ApiClient.anonymous(port)
                .post("/capture", Map.of("url", "https://x.com", "title", "a", "companyName", "b"))
                .status())
        .isEqualTo(401);
    ApiClient api = ApiClient.newUser(port);
    assertThat(
            api.post(
                    "/capture",
                    Map.of("url", "file:///etc/passwd", "title", "a", "companyName", "b"))
                .status())
        .isEqualTo(400);
  }
}
