package com.hireperch.stats;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Response shapes for the dashboard. Rates are 0..1; null when there is nothing to divide by. */
public final class StatsDtos {

  private StatsDtos() {}

  /**
   * @param sent applications sent in the period (applied date in range)
   * @param sentPreviousPeriod same count for the period before, for the trend; null for "all time"
   * @param responded sent applications that heard back (interview, offer or rejection)
   * @param interviews sent applications that reached an interview (or went straight to an offer)
   * @param offers sent applications that reached an offer
   * @param medianDaysToReply median days from applying to the first reply, null without replies
   * @param byStatus current count per status over all applications, saved ones included
   */
  public record Overview(
      Integer days,
      long sent,
      Long sentPreviousPeriod,
      long responded,
      Double responseRate,
      long interviews,
      long offers,
      Double medianDaysToReply,
      Map<String, Long> byStatus) {}

  public record SourceStat(String source, long sent, long responded, Double responseRate) {}

  public record WeekStat(LocalDate weekStart, long sent) {}

  public record Activity(int weeks, List<WeekStat> series) {}
}
