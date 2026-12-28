package com.hireperch.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PairRequest(@NotBlank @Size(max = 20) String code) {}
