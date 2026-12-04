package com.hirelane.capture;

import static org.assertj.core.api.Assertions.assertThat;

import com.hirelane.support.ApiClient;
import com.hirelane.support.IntegrationTest;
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
