package com.hireperch.autofill;

import com.hireperch.ai.AiClient;
import com.hireperch.common.BadRequestException;
import com.hireperch.profile.ProfileData;
import com.hireperch.resume.ResumeService;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

/**
 * Reads a profile draft out of a résumé so the user does not start from an empty form. The draft is
 * returned for review and never saved here.
 */
@Service
public class ProfileImportService {

  private final ResumeService resumes;
  private final AiClient ai;
  private final Resource template;

  public ProfileImportService(
      ResumeService resumes,
      AiClient ai,
      @Value("classpath:prompts/profile.st") Resource template) {
    this.resumes = resumes;
    this.ai = ai;
    this.template = template;
  }

  public ProfileData fromResume(UUID userId, UUID requestedResumeId) {
    ai.requireEnabled();
    UUID resumeId = requestedResumeId != null ? requestedResumeId : resumes.defaultResumeId(userId);
    if (resumeId == null) throw new BadRequestException("Upload a résumé first");
    String text = ai.truncate(resumes.load(userId, resumeId).getExtractedText());
    if (text.isBlank()) {
      throw new BadRequestException(
          "This résumé has no readable text (it may be a scanned image). Upload a text PDF.");
    }
    return ai.call("profile", template, Map.of("resume", text), ProfileData.class).normalized();
  }
}
