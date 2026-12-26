package com.hireperch.company;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository extends JpaRepository<Company, UUID> {

  Optional<Company> findByUserIdAndNameIgnoreCase(UUID userId, String name);

  List<Company> findTop20ByUserIdAndNameContainingIgnoreCaseOrderByNameAsc(UUID userId, String q);
}
