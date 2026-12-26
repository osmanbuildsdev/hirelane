package com.hireperch.autofill.dto;

import java.util.List;

/** Structured output the model returns for one question. Bank entries are "B1", "B2", ... */
public record OneAnswer(String answer, String confidence, List<String> usedBankRefs) {}
