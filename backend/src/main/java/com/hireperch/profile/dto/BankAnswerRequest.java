package com.hireperch.profile.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BankAnswerRequest(
    @NotBlank @Size(max = 500) String question, @NotBlank @Size(max = 5000) String answer) {}
