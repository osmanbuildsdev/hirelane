package com.hireperch.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
    @NotBlank @Email @Size(max = 320) String email,
    @NotBlank @Size(min = 8, max = 72, message = "must be 8 to 72 characters") String password,
    @Size(max = 200) String fullName,
    @Pattern(regexp = "en|tr", message = "must be 'en' or 'tr'") String locale) {}
