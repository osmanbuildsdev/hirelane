package com.hireperch.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.hireperch.support.ApiClient;
import com.hireperch.support.IntegrationTest;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;

@IntegrationTest
class ApplicationFlowIT {

  @Value("${local.server.port}")
  int port;

  ApiClient api;

  @BeforeEach
  void setUp() {
    api = ApiClient.newUser(port);
  }

  private String create(String company, String title, String status) {
    var res =
        api.post("/applications", Map.of("companyName", company, "title", title, "status", status));
    assertThat(res.status()).isEqualTo(201);
    return (String) res.body().get("id");
  }

  private List<String> column(String status) {
    return api.getList("/applications/board").body().stream()
        .filter(a -> a.get("status").equals(status))
        .map(a -> (String) a.get("title"))
        .toList();
  }

  @Test
  void createReusesCompanyCaseInsensitively() {
    var a = api.post("/applications", Map.of("companyName", "Acme", "title", "Backend"));
    var b = api.post("/applications", Map.of("companyName", "  acme ", "title", "Frontend"));
    assertThat(a.body().get("status")).isEqualTo("SAVED");
    assertThat(((Map<?, ?>) a.body().get("company")).get("id"))
        .isEqualTo(((Map<?, ?>) b.body().get("company")).get("id"));
  }

  @Test
  void moveReordersWithinAndAcrossColumns() {
    create("A", "one", "SAVED");
    String two = create("B", "two", "SAVED");
    create("C", "three", "SAVED");
    create("D", "applied", "APPLIED");

    api.patch("/applications/" + two + "/move", Map.of("status", "SAVED", "position", 0));
    assertThat(column("SAVED")).containsExactly("two", "one", "three");

    var moved =
        api.patch("/applications/" + two + "/move", Map.of("status", "APPLIED", "position", 1));
    assertThat(moved.status()).isEqualTo(200);
    assertThat(moved.body().get("appliedAt")).isNotNull();
    assertThat(column("SAVED")).containsExactly("one", "three");
    assertThat(column("APPLIED")).containsExactly("applied", "two");

    // positions stay dense (0..n-1) in every column
    var board = api.getList("/applications/board").body();
    assertThat(
            board.stream()
                .filter(x -> x.get("status").equals("SAVED"))
                .map(x -> x.get("boardPosition")))
        .containsExactly(0, 1);

    var events = api.getList("/applications/" + two + "/events").body();
    assertThat(events.getFirst())
        .containsEntry("type", "STATUS_CHANGED")
        .containsEntry("toStatus", "APPLIED");
  }

  @Test
  void deleteClosesTheGap() {
    create("A", "one", "SAVED");
    String two = create("B", "two", "SAVED");
    create("C", "three", "SAVED");
    assertThat(api.delete("/applications/" + two).status()).isEqualTo(204);
    var saved =
        api.getList("/applications/board").body().stream()
            .filter(x -> x.get("status").equals("SAVED"))
            .map(x -> x.get("boardPosition"))
            .toList();
    assertThat(saved).containsExactly(0, 1);
  }

  @Test
  void notesAppearOnTheTimeline() {
    String id = create("Acme", "Backend", "APPLIED");
    var note = api.post("/applications/" + id + "/notes", Map.of("text", "  Recruiter: Ayşe  "));
    assertThat(note.status()).isEqualTo(201);
    assertThat(note.body()).containsEntry("text", "Recruiter: Ayşe");
    var events = api.getList("/applications/" + id + "/events").body();
    assertThat(events).extracting(e -> e.get("type")).containsExactly("NOTE_ADDED", "CREATED");
  }

  @Test
  void listFiltersSearchesAndPages() {
    create("Kestrel Pay", "Java Developer", "APPLIED");
    create("Atlas", "React Developer", "SAVED");
    create("Northwind", "Data_Engineer", "REJECTED");

    var byQuery = api.get("/applications?q=kestrel");
    assertThat(byQuery.body().get("totalElements")).isEqualTo(1);

    var byStatus = api.get("/applications?status=SAVED&status=APPLIED&sort=title,asc");
    assertThat((List<?>) byStatus.body().get("content")).hasSize(2);

    // "_" is a literal, not a LIKE wildcard
    assertThat(api.get("/applications?q=a_e").body().get("totalElements")).isEqualTo(1);

    var paged = api.get("/applications?size=2&page=1");
    assertThat(paged.body()).containsEntry("totalElements", 3).containsEntry("totalPages", 2);

    assertThat(api.get("/applications?sort=password,asc").status()).isEqualTo(400);
    assertThat(api.get("/applications?size=1000").status()).isEqualTo(400);
  }

  @Test
  void validationRejectsBadInput() {
    var res =
        api.post(
            "/applications",
            Map.of(
                "companyName",
                "",
                "title",
                "x",
                "jobUrl",
                "javascript:alert(1)",
                "salaryMin",
                10,
                "salaryMax",
                5));
    assertThat(res.status()).isEqualTo(400);
    assertThat((List<?>) res.body().get("errors")).hasSizeGreaterThanOrEqualTo(3);
  }
}
