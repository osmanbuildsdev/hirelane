package com.hireperch.stats;

import static org.assertj.core.api.Assertions.assertThat;

import com.hireperch.support.ApiClient;
import com.hireperch.support.IntegrationTest;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class StatsIT {

  @Value("${local.server.port}")
  int port;

  @Autowired JdbcTemplate jdbc;

  private String create(ApiClient api, String company, String source, String status) {
    return (String)
        api.post(
                "/applications",
                Map.of("companyName", company, "title", "Dev", "source", source, "status", status))
            .body()
            .get("id");
  }

  @Test
  void overviewCountsRepliesFromTheTimeline() {
    ApiClient api = ApiClient.newUser(port);
    create(api, "Saved Co", "LINKEDIN", "SAVED");
    create(api, "Quiet Co", "LINKEDIN", "APPLIED");
    String interviewed = create(api, "Talks Co", "REFERRAL", "APPLIED");
    api.patch(
        "/applications/" + interviewed + "/move", Map.of("status", "INTERVIEW", "position", 0));
    // reached interview, then withdrew: still counts as heard back and interviewed
    api.patch(
        "/applications/" + interviewed + "/move", Map.of("status", "WITHDRAWN", "position", 0));
    String offer = create(api, "Yes Co", "REFERRAL", "APPLIED");
    api.patch("/applications/" + offer + "/move", Map.of("status", "OFFER", "position", 0));

    var o = api.get("/stats/overview").body();
    assertThat(o)
        .containsEntry("sent", 3)
        .containsEntry("responded", 2)
        .containsEntry("interviews", 2)
        .containsEntry("offers", 1)
        .containsEntry("responseRate", 0.667);
    @SuppressWarnings("unchecked")
    var byStatus = (Map<String, Object>) o.get("byStatus");
    assertThat(byStatus)
        .containsEntry("SAVED", 1)
        .containsEntry("APPLIED", 1)
        .containsEntry("WITHDRAWN", 1)
        .containsEntry("OFFER", 1);
    assertThat(o.get("sentPreviousPeriod")).isNull();
    assertThat(o.get("medianDaysToReply")).isNotNull();
  }

  @Test
  void periodFilterAndPreviousPeriod() {
    ApiClient api = ApiClient.newUser(port);
    create(api, "New", "LINKEDIN", "APPLIED");
    String old = create(api, "Old", "LINKEDIN", "APPLIED");
    jdbc.update(
        "update job_applications set applied_at = now() - interval '45 days' where id = ?",
        UUID.fromString(old));

    var o = api.get("/stats/overview?days=30").body();
    assertThat(o)
        .containsEntry("days", 30)
        .containsEntry("sent", 1)
        .containsEntry("sentPreviousPeriod", 1);
    assertThat(api.get("/stats/overview?days=0").status()).isEqualTo(400);
  }

  @Test
  void sourcesAndWeeklyActivity() {
    ApiClient api = ApiClient.newUser(port);
    create(api, "A", "LINKEDIN", "APPLIED");
    create(api, "B", "LINKEDIN", "REJECTED");
    create(api, "C", "REFERRAL", "APPLIED");

    List<Map<String, Object>> sources = api.getList("/stats/sources").body();
    assertThat(sources.getFirst())
        .containsEntry("source", "LINKEDIN")
        .containsEntry("sent", 2)
        .containsEntry("responded", 1)
        .containsEntry("responseRate", 0.5);

    var activity = api.get("/stats/activity?weeks=12").body();
    @SuppressWarnings("unchecked")
    var series = (List<Map<String, Object>>) activity.get("series");
    assertThat(series).hasSize(12);
    assertThat(series.getLast()).containsEntry("sent", 3);
    assertThat(series.getFirst()).containsEntry("sent", 0);
  }

  @Test
  void statsAreScopedToTheUser() {
    ApiClient a = ApiClient.newUser(port);
    create(a, "Mine", "LINKEDIN", "APPLIED");
    ApiClient b = ApiClient.newUser(port);
    assertThat(b.get("/stats/overview").body())
        .containsEntry("sent", 0)
        .containsEntry("responseRate", null);
    assertThat(b.getList("/stats/sources").body()).isEmpty();
  }
}
