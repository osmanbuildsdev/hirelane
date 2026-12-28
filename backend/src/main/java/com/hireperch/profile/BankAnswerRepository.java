package com.hireperch.profile;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BankAnswerRepository extends JpaRepository<BankAnswer, UUID> {

  List<BankAnswer> findByUserIdOrderByCreatedAtAsc(UUID userId);

  Optional<BankAnswer> findByIdAndUserId(UUID id, UUID userId);

  long countByUserId(UUID userId);
}
