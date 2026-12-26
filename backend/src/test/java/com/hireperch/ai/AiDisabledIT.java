package com.hireperch.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.hireperch.support.ApiClient;
import com.hireperch.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

/** Default config: no provider. The app must work and say clearly that AI is off. */
@IntegrationTest
class AiDisabledIT {

  @Value("${local.server.port}")
  int port;

  @Test
  void matchingIsUnavailableButEverythingElseWorks() {
    ApiClient api = ApiClient.newUser(port);
    assertThat(api.get("/ai/status").body()).containsEntry("enabled", false);
    String id =
        (String)
            api.post(
                    "/applications",
                    Map.of("companyName", "A", "title", "B", "description", "Java"))
                .body()
                .get("id");
    var res = api.post("/applications/" + id + "/match", Map.of());
    assertThat(res.status()).isEqualTo(503);
    assertThat(res.body()).containsEntry("title", "AI is turned off");
  }
}
