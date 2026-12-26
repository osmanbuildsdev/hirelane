package com.hireperch.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.hireperch.support.ApiClient;
import com.hireperch.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

/** IDOR: a user must not read or change another user's data, and must not learn it exists. */
@IntegrationTest
class ApplicationIsolationIT {

  @Value("${local.server.port}")
  int port;

  @Test
  void otherUsersApplicationsAreInvisible() {
    ApiClient alice = ApiClient.newUser(port);
    ApiClient mallory = ApiClient.newUser(port);
    String id =
        (String)
            alice
                .post("/applications", Map.of("companyName", "Acme", "title", "Secret"))
                .body()
                .get("id");
    String path = "/applications/" + id;

    assertThat(mallory.get(path).status()).isEqualTo(404);
    assertThat(mallory.patch(path, Map.of("title", "pwned")).status()).isEqualTo(404);
    assertThat(mallory.patch(path + "/move", Map.of("status", "OFFER", "position", 0)).status())
        .isEqualTo(404);
    assertThat(mallory.post(path + "/notes", Map.of("text", "hi")).status()).isEqualTo(404);
    assertThat(mallory.getList(path + "/events").status()).isEqualTo(404);
    assertThat(mallory.delete(path).status()).isEqualTo(404);

    assertThat(mallory.getList("/applications/board").body()).isEmpty();
    assertThat(mallory.get("/applications?q=Secret").body().get("totalElements")).isEqualTo(0);
    assertThat(mallory.getList("/companies?q=Acme").body()).isEmpty();

    // Alice's data is untouched
    var mine = alice.get(path).body();
    assertThat(mine).containsEntry("title", "Secret").containsEntry("status", "SAVED");
  }

  @Test
  void unauthenticatedRequestsAreRejected() {
    ApiClient anon = ApiClient.anonymous(port);
    assertThat(anon.getList("/applications/board").status()).isEqualTo(401);
    assertThat(anon.post("/applications", Map.of("companyName", "A", "title", "B")).status())
        .isEqualTo(401);
  }
}
