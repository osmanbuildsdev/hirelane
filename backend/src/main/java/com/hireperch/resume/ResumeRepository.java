package com.hireperch.resume;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ResumeRepository extends JpaRepository<Resume, UUID> {

  List<Resume> findByUserIdOrderByCreatedAtDesc(UUID userId);

  Optional<Resume> findByIdAndUserId(UUID id, UUID userId);

  Optional<Resume> findFirstByUserIdAndIsDefaultTrue(UUID userId);

  boolean existsByIdAndUserId(UUID id, UUID userId);

  long countByUserId(UUID userId);

  @Modifying(flushAutomatically = true)
  @Query("update Resume r set r.isDefault = false where r.userId = :userId and r.isDefault = true")
  int clearDefault(UUID userId);

  /** [resumeId, applications using it, applications that heard back]. */
  @Query(
      """
      select a.resumeId, count(a),
             sum(case when a.status in (com.hireperch.application.ApplicationStatus.INTERVIEW,
                                        com.hireperch.application.ApplicationStatus.OFFER,
                                        com.hireperch.application.ApplicationStatus.REJECTED)
                 then 1 else 0 end)
      from JobApplication a
      where a.userId = :userId and a.resumeId is not null
      group by a.resumeId
      """)
  List<Object[]> usageByResume(UUID userId);
}
