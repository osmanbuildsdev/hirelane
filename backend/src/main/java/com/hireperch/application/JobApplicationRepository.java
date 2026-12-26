package com.hireperch.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface JobApplicationRepository
    extends JpaRepository<JobApplication, UUID>, JpaSpecificationExecutor<JobApplication> {

  /** Every lookup is scoped by owner: another user's id behaves exactly like a missing id. */
  @EntityGraph(attributePaths = "company")
  Optional<JobApplication> findByIdAndUserId(UUID id, UUID userId);

  @EntityGraph(attributePaths = "company")
  List<JobApplication> findByUserIdOrderByStatusAscBoardPositionAsc(UUID userId);

  @EntityGraph(attributePaths = "company")
  Optional<JobApplication> findFirstByUserIdAndJobUrl(UUID userId, String jobUrl);

  int countByUserIdAndStatus(UUID userId, ApplicationStatus status);

  /** Serializes board writes per user so concurrent moves cannot corrupt positions. */
  @Query(
      value =
          "select count(*) from (select pg_advisory_xact_lock(hashtext(cast(:userId as text)))) l",
      nativeQuery = true)
  long lockBoard(UUID userId);

  @Modifying(flushAutomatically = true)
  @Query(
      """
      update JobApplication a set a.boardPosition = a.boardPosition - 1
      where a.userId = :userId and a.status = :status and a.boardPosition > :position
      """)
  int closeGap(UUID userId, ApplicationStatus status, int position);

  @Modifying(flushAutomatically = true)
  @Query(
      """
      update JobApplication a set a.boardPosition = a.boardPosition + 1
      where a.userId = :userId and a.status = :status and a.boardPosition >= :position
      """)
  int openGap(UUID userId, ApplicationStatus status, int position);
}
