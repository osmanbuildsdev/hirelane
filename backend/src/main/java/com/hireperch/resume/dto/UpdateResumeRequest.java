package com.hireperch.resume.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;

/** Partial update. Only {@code isDefault=true} is accepted: pick another résumé to change it. */
public record UpdateResumeRequest(@Size(min = 1, max = 120) String label, Boolean isDefault) {

  @AssertTrue(message = "isDefault can only be set to true")
  public boolean isDefaultFlagValid() {
    return isDefault == null || isDefault;
  }
}
