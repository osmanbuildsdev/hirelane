package com.hireperch.stats;

import com.hireperch.stats.StatsDtos.Activity;
import com.hireperch.stats.StatsDtos.Overview;
import com.hireperch.stats.StatsDtos.SourceStat;
import com.hireperch.stats.StatsDtos.WeekStat;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dashboard queries in plain SQL: they lean on PostgreSQL (FILTER, percentile_cont,
 * generate_series) and read many rows, which an ORM would only make slower.
 *
 * <p>"Heard back" means the application reached INTERVIEW, OFFER or REJECTED at any point (from the
 * timeline), not only its current status, so a later withdrawal does not erase a reply.
 */
@Service
public class StatsService {

  private static final String REPLIED =
      """
      (a.status in ('INTERVIEW', 'OFFER', 'REJECTED') or exists (
         select 1 from application_events e
         where e.application_id = a.id and e.to_status in ('INTERVIEW', 'OFFER', 'REJECTED')))
      """;
  private static final String INTERVIEWED =
      """
      (a.status in ('INTERVIEW', 'OFFER') or exists (
         select 1 from application_events e
         where e.application_id = a.id and e.to_status in ('INTERVIEW', 'OFFER')))
      """;
  private static final String OFFERED =
      """
      (a.status = 'OFFER' or exists (
         select 1 from application_events e where e.application_id = a.id and e.to_status = 'OFFER'))
      """;

  private final JdbcClient jdbc;
  private final Clock clock;

  public StatsService(JdbcClient jdbc, Clock clock) {
    this.jdbc = jdbc;
    this.clock = clock;
  }

  @Transactional(readOnly = true)
  public Overview overview(UUID userId, Integer days) {
    Instant now = clock.instant();
    Timestamp since = days == null ? null : Timestamp.from(now.minus(Duration.ofDays(days)));

    var counts =
        jdbc.sql(
                """
                select count(*) as sent,
                       count(*) filter (where %s) as responded,
                       count(*) filter (where %s) as interviews,
                       count(*) filter (where %s) as offers
                from job_applications a
                where a.user_id = :userId and a.applied_at is not null
                  and (cast(:since as timestamptz) is null or a.applied_at >= :since)
                """
                    .formatted(REPLIED, INTERVIEWED, OFFERED))
            .param("userId", userId)
            .param("since", since)
            .query(
                (rs, i) -> new long[] {rs.getLong(1), rs.getLong(2), rs.getLong(3), rs.getLong(4)})
            .single();

    Long previous = null;
    if (days != null) {
      previous =
          jdbc.sql(
                  """
                  select count(*) from job_applications
                  where user_id = :userId and applied_at >= :from and applied_at < :to
                  """)
              .param("userId", userId)
              .param("from", Timestamp.from(now.minus(Duration.ofDays(2L * days))))
              .param("to", since)
              .query(Long.class)
              .single();
    }

    Double median =
        jdbc.sql(
                """
                select percentile_cont(0.5) within group (order by extract(epoch from first_reply - a.applied_at) / 86400)
                from job_applications a
                join lateral (
                  select min(e.created_at) as first_reply from application_events e
                  where e.application_id = a.id and e.to_status in ('INTERVIEW', 'OFFER', 'REJECTED')
                ) r on r.first_reply is not null
                where a.user_id = :userId and a.applied_at is not null and r.first_reply >= a.applied_at
                  and (cast(:since as timestamptz) is null or a.applied_at >= :since)
                """)
            .param("userId", userId)
            .param("since", since)
            .query((rs, i) -> rs.getObject(1) == null ? null : rs.getDouble(1))
            .optional()
            .orElse(null);

    Map<String, Long> byStatus = new LinkedHashMap<>();
    for (String s : List.of("SAVED", "APPLIED", "INTERVIEW", "OFFER", "REJECTED", "WITHDRAWN"))
      byStatus.put(s, 0L);
    jdbc.sql(
            "select status, count(*) from job_applications where user_id = :userId group by status")
        .param("userId", userId)
        .query((rs, i) -> Map.entry(rs.getString(1), rs.getLong(2)))
        .list()
        .forEach(e -> byStatus.put(e.getKey(), e.getValue()));

    return new Overview(
        days,
        counts[0],
        previous,
        counts[1],
        rate(counts[1], counts[0]),
        counts[2],
        counts[3],
        median == null ? null : Math.round(median * 10) / 10.0,
        byStatus);
  }

  @Transactional(readOnly = true)
  public List<SourceStat> sources(UUID userId, Integer days) {
    Timestamp since =
        days == null ? null : Timestamp.from(clock.instant().minus(Duration.ofDays(days)));
    return jdbc.sql(
            """
            select coalesce(a.source, 'OTHER') as source, count(*) as sent,
                   count(*) filter (where %s) as responded
            from job_applications a
            where a.user_id = :userId and a.applied_at is not null
              and (cast(:since as timestamptz) is null or a.applied_at >= :since)
            group by 1
            order by sent desc, source
            """
                .formatted(REPLIED))
        .param("userId", userId)
        .param("since", since)
        .query((rs, i) -> {
          long sent = rs.getLong("sent");
          long responded = rs.getLong("responded");
          return new SourceStat(rs.getString("source"), sent, responded, rate(responded, sent));
        })
        .list();
  }

  /** Applications sent per ISO week (Monday start, UTC), oldest first, empty weeks included. */
  @Transactional(readOnly = true)
  public Activity activity(UUID userId, int weeks) {
    List<WeekStat> series =
        jdbc.sql(
                """
                select cast(w.week_start as date) as week_start, count(a.id) as sent
                from generate_series(
                       date_trunc('week', cast(:now as timestamptz) at time zone 'UTC') - make_interval(weeks => :weeks - 1),
                       date_trunc('week', cast(:now as timestamptz) at time zone 'UTC'),
                       interval '1 week') as w(week_start)
                left join job_applications a
                  on a.user_id = :userId
                 and (a.applied_at at time zone 'UTC') >= w.week_start
                 and (a.applied_at at time zone 'UTC') < w.week_start + interval '1 week'
                group by w.week_start
                order by w.week_start
                """)
            .param("userId", userId)
            .param("weeks", weeks)
            .param("now", Timestamp.from(clock.instant()))
            .query(
                (rs, i) -> new WeekStat(rs.getDate("week_start").toLocalDate(), rs.getLong("sent")))
            .list();
    return new Activity(weeks, series);
  }

  private static Double rate(long part, long whole) {
    return whole == 0 ? null : Math.round(part * 1000.0 / whole) / 1000.0;
  }
}
