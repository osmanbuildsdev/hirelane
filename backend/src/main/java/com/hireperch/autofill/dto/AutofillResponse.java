package com.hireperch.autofill.dto;

import java.util.List;
import java.util.UUID;

/**
 * @param applicationId the saved application the answers were written for, or null
 * @param model the model that wrote the answers, e.g. "ollama:llama3.1:8b"
 */
public record AutofillResponse(UUID applicationId, String model, List<Answer> answers) {

  /**
   * @param answer empty when the model had nothing it could honestly say
   * @param confidence high | medium | low; low answers need the user's attention most
   * @param usedAnswerIds answer bank entries the text was based on
   */
  public record Answer(String id, String answer, String confidence, List<UUID> usedAnswerIds) {}
}
