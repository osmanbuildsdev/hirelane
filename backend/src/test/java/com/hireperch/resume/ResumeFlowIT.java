package com.hireperch.resume;

import static org.assertj.core.api.Assertions.assertThat;

import com.hireperch.support.ApiClient;
import com.hireperch.support.IntegrationTest;
import com.hireperch.support.TestPdfs;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

@IntegrationTest
class ResumeFlowIT {

  @Value("${local.server.port}")
  int port;

  ApiClient api;

  @BeforeEach
  void setUp() {
    api = ApiClient.newUser(port);
  }

  private Map<String, Object> upload(String name) {
    var res =
        api.upload(
            "/resumes", TestPdfs.withText("Backend Engineer", "Java Spring Boot PostgreSQL"), name);
    assertThat(res.status()).isEqualTo(201);
    return res.body();
  }

  @Test
  void firstUploadBecomesDefaultAndNewApplicationsUseIt() {
    var first = upload("backend-cv-v3.pdf");
    assertThat(first)
        .containsEntry("label", "backend-cv-v3")
        .containsEntry("isDefault", true)
        .containsEntry("hasText", true);
    var second = upload("frontend.pdf");
    assertThat(second).containsEntry("isDefault", false);

    var app = api.post("/applications", Map.of("companyName", "Acme", "title", "Dev")).body();
    assertThat(app.get("resumeId")).isEqualTo(first.get("id"));

    // switching the default keeps exactly one default
    api.patch("/resumes/" + second.get("id"), Map.of("isDefault", true));
    var list = api.getList("/resumes").body();
    assertThat(list.stream().filter(r -> Boolean.TRUE.equals(r.get("isDefault")))).hasSize(1);
    assertThat(
            list.stream()
                .filter(r -> r.get("id").equals(first.get("id")))
                .findFirst()
                .orElseThrow())
        .containsEntry("usedIn", 1);
  }

  @Test
  void rejectsFilesThatAreNotPdfs() {
    var res =
        api.upload("/resumes", "<html>not a pdf</html>".getBytes(StandardCharsets.UTF_8), "cv.pdf");
    assertThat(res.status()).isEqualTo(400);
    assertThat(api.getList("/resumes").body()).isEmpty();
  }

  @Test
  void downloadsTheOriginalFile() {
    var r = upload("cv.pdf");
    var file = api.getBytes("/resumes/" + r.get("id") + "/file");
    assertThat(file.status()).isEqualTo(200);
    assertThat(new String(file.body(), 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
  }

  @Test
  void deletingTheDefaultPromotesAnotherAndDetachesApplications() {
    var a = upload("a.pdf");
    var b = upload("b.pdf");
    var app = api.post("/applications", Map.of("companyName", "Acme", "title", "Dev")).body();
    assertThat(api.delete("/resumes/" + a.get("id")).status()).isEqualTo(204);

    List<Map<String, Object>> list = api.getList("/resumes").body();
    assertThat(list)
        .singleElement()
        .satisfies(
            r -> assertThat(r).containsEntry("id", b.get("id")).containsEntry("isDefault", true));
    assertThat(api.get("/applications/" + app.get("id")).body().get("resumeId")).isNull();
  }

  @Test
  void otherUsersCannotReachResumes() {
    var r = upload("private.pdf");
    ApiClient other = ApiClient.newUser(port);
    String path = "/resumes/" + r.get("id");
    assertThat(other.getBytes(path + "/file").status()).isEqualTo(404);
    assertThat(other.patch(path, Map.of("label", "x")).status()).isEqualTo(404);
    assertThat(other.delete(path).status()).isEqualTo(404);
    assertThat(other.getList("/resumes").body()).isEmpty();
    // nor attach someone else's résumé to their own application
    var res =
        other.post(
            "/applications", Map.of("companyName", "A", "title", "B", "resumeId", r.get("id")));
    assertThat(res.status()).isEqualTo(400);
  }
}
