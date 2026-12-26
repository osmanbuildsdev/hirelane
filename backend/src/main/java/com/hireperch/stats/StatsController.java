package com.hireperch.stats;

import com.hireperch.common.BadRequestException;
import com.hireperch.common.CurrentUser;
import com.hireperch.stats.StatsDtos.Activity;
import com.hireperch.stats.StatsDtos.Overview;
import com.hireperch.stats.StatsDtos.SourceStat;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** {@code days} limits to applications sent in the last N days; omit it for all time. */
@RestController
@RequestMapping("/api/v1/stats")
public class StatsController {

  private final StatsService stats;

  public StatsController(StatsService stats) {
    this.stats = stats;
  }

  @GetMapping("/overview")
  public Overview overview(
      @AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) Integer days) {
    return stats.overview(CurrentUser.id(jwt), checkDays(days));
  }

  @GetMapping("/sources")
  public List<SourceStat> sources(
      @AuthenticationPrincipal Jwt jwt, @RequestParam(required = false) Integer days) {
    return stats.sources(CurrentUser.id(jwt), checkDays(days));
  }

  @GetMapping("/activity")
  public Activity activity(
      @AuthenticationPrincipal Jwt jwt,
      @RequestParam(defaultValue = "12") @Min(1) @Max(52) int weeks) {
    return stats.activity(CurrentUser.id(jwt), weeks);
  }

  private static Integer checkDays(Integer days) {
    if (days != null && (days < 1 || days > 3650))
      throw new BadRequestException("days must be 1..3650");
    return days;
  }
}
