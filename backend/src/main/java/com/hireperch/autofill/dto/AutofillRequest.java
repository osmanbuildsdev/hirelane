package com.hireperch.autofill.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/**
 * Questions the extension found on an application form that the profile alone cannot answer.
 *
 * @param applicationId the saved application this form belongs to, if the extension knows it
 * @param job the posting as read from the page; a saved application's description wins over it
 */
public record AutofillRequest(
    UUID applicationId, @Valid Job job, @NotEmpty @Size(max = 25) List<@Valid Question> questions) {

  public record Job(
      @Size(max = 1000) String url,
      @Size(max = 200) String title,
      @Size(max = 200) String companyName,
      @Size(max = 50_000) String description) {}

  /**
   * @param id the extension's own reference for the field, echoed back
   * @param type text | textarea | select | radio | number ...
   * @param maxLength the field's maxlength, if it has one
   * @param options the allowed values for select and radio fields
   */
  public record Question(
      @NotBlank @Size(max = 100) String id,
      @NotBlank @Size(max = 1000) String label,
      @Size(max = 20) String type,
      @Min(1) @Max(100_000) Integer maxLength,
      @Size(max = 100) List<@Size(max = 300) String> options) {}
}
