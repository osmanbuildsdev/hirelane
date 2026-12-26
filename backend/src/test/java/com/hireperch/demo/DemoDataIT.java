package com.hireperch.demo;

import static org.assertj.core.api.Assertions.assertThat;

import com.hireperch.support.ApiClient;
import com.hireperch.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.test.context.TestPropertySource;

@IntegrationTest
@TestPropertySource(properties = "hireperch.demo.enabled=true")
class DemoDataIT {

  @Value("${local.server.port}")
  int port;

  @Autowired DemoDataLoader loader;

  @Test
  void seedsAConsistentDemoAccountOnce() throws Exception {
    loader.run(null); // second run must be a no-op
    ApiClient anon = ApiClient.anonymous(port);
    var login =
        anon.post(
            "/auth/login",
            Map.of("email", DemoDataLoader.EMAIL, "password", DemoDataLoader.PASSWORD));
    assertThat(login.status()).isEqualTo(200);
    ApiClient demo = ApiClient.withToken(port, (String) login.body().get("accessToken"));

    var board = demo.getList("/applications/board").body();
    assertThat(board).hasSize(25);
    // board positions are dense per column
    for (String status :
        new String[] {"SAVED", "APPLIED", "INTERVIEW", "OFFER", "REJECTED", "WITHDRAWN"}) {
      var positions =
          board.stream()
              .filter(a -> a.get("status").equals(status))
              .map(a -> (Integer) a.get("boardPosition"))
              .sorted()
              .toList();
      for (int i = 0; i < positions.size(); i++) assertThat(positions.get(i)).isEqualTo(i);
    }

    var stats = demo.get("/stats/overview").body();
    assertThat(stats).containsEntry("sent", 21).containsEntry("offers", 1);
    assertThat(demo.getList("/resumes").body())
        .singleElement()
        .satisfies(r -> assertThat(r).containsEntry("hasText", true));
  }
}
