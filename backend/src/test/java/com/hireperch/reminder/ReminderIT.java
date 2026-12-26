package com.hireperch.reminder;

import static org.assertj.core.api.Assertions.assertThat;

import com.hireperch.support.ApiClient;
import com.hireperch.support.IntegrationTest;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;

@IntegrationTest
class ReminderIT {

  @Value("${local.server.port}")
  int port;

  @Autowired JdbcTemplate jdbc;
  @Autowired ReminderService reminders;

  private String applied(ApiClient api, int quietDays) {
    String id =
        (String)
            api.post(
                    "/applications",
                    Map.of("companyName", "Acme", "title", "Dev", "status", "APPLIED"))
                .body()
                .get("id");
    jdbc.update(
        "update job_applications set last_activity_at = now() - make_interval(days => ?) where id = ?",
        quietDays,
        UUID.fromString(id));
    return id;
  }

  @Test
  void quietAppliedApplicationsGetOneReminder() {
    ApiClient api = ApiClient.newUser(port);
    String quiet = applied(api, 9);
    applied(api, 2);

    reminders.generateDue();
    reminders.generateDue(); // idempotent

    var due = api.getList("/reminders").body();
    assertThat(due)
        .singleElement()
        .satisfies(r ->
            assertThat(r).containsEntry("applicationId", quiet).containsEntry("daysWaiting", 9));

    // dismissing sticks until something new happens on the application
    String reminderId = (String) due.getFirst().get("id");
    assertThat(api.patch("/reminders/" + reminderId, Map.of("status", "DISMISSED")).status())
        .isEqualTo(204);
    reminders.generateDue();
    assertThat(api.getList("/reminders").body()).isEmpty();
  }

  @Test
  void snoozeHidesUntilDueAndActivityClosesIt() {
    ApiClient api = ApiClient.newUser(port);
    String id = applied(api, 10);
    reminders.generateDue();
    String reminderId = (String) api.getList("/reminders").body().getFirst().get("id");

    assertThat(api.post("/reminders/" + reminderId + "/snooze", Map.of("days", 3)).status())
        .isEqualTo(204);
    assertThat(api.getList("/reminders").body()).isEmpty();

    // moving the card to Interview makes the reminder moot
    api.patch("/applications/" + id + "/move", Map.of("status", "INTERVIEW", "position", 0));
    jdbc.update("update reminders set due_at = now() where id = ?", UUID.fromString(reminderId));
    assertThat(api.getList("/reminders").body()).isEmpty();
  }

  @Test
  void respectsEachUsersFollowUpSetting() {
    ApiClient patient = ApiClient.newUser(port);
    patient.patch("/me/settings", Map.of("followUpDays", 14));
    applied(patient, 9);
    reminders.generateDue();
    assertThat(patient.getList("/reminders").body()).isEmpty();
  }

  @Test
  void otherUsersCannotTouchMyReminders() {
    ApiClient api = ApiClient.newUser(port);
    applied(api, 9);
    reminders.generateDue();
    String reminderId = (String) api.getList("/reminders").body().getFirst().get("id");
    ApiClient other = ApiClient.newUser(port);
    assertThat(other.getList("/reminders").body()).isEmpty();
    assertThat(other.patch("/reminders/" + reminderId, Map.of("status", "DONE")).status())
        .isEqualTo(404);
    assertThat(other.post("/reminders/" + reminderId + "/snooze", Map.of("days", 1)).status())
        .isEqualTo(404);
  }
}
