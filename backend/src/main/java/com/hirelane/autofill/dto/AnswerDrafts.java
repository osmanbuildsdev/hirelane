package com.hirelane.autofill.dto;

import java.util.List;

/** Structured output the model must return. Bank entries are referenced as "B1", "B2", ... */
public record AnswerDrafts(List<Draft> answers) {

  public record Draft(String id, String answer, String confidence, List<String> usedBankRefs) {}
}
