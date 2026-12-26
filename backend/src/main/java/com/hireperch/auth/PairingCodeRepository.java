package com.hireperch.auth;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface PairingCodeRepository extends JpaRepository<PairingCode, UUID> {

  List<PairingCode> findByCodeHash(String codeHash);

  /** A new code replaces the user's earlier ones, used or not. */
  @Modifying
  @Query("delete from PairingCode p where p.userId = :userId")
  void deleteByUserId(UUID userId);
}
