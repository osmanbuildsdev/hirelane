package com.hireperch.ai;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MatchResultRepository extends JpaRepository<MatchResult, UUID> {

  Optional<MatchResult> findFirstByApplicationIdAndResumeIdAndInputHashOrderByCreatedAtDesc(
      UUID applicationId, UUID resumeId, String inputHash);

  Optional<MatchResult> findFirstByApplicationIdOrderByCreatedAtDesc(UUID applicationId);
}
