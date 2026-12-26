package com.hireperch.profile.dto;

import com.hireperch.profile.BankAnswer;
import java.time.Instant;
import java.util.UUID;

public record BankAnswerResponse(
    UUID id, String question, String answer, Instant createdAt, Instant updatedAt) {

  public static BankAnswerResponse from(BankAnswer a) {
    return new BankAnswerResponse(
        a.getId(), a.getQuestion(), a.getAnswer(), a.getCreatedAt(), a.getUpdatedAt());
  }
}
