package com.hireperch.resume;

import com.hireperch.common.BadRequestException;
import com.hireperch.common.NotFoundException;
import com.hireperch.resume.dto.ResumeResponse;
import com.hireperch.resume.dto.UpdateResumeRequest;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ResumeService {

  static final long MAX_BYTES = 5 * 1024 * 1024;
  static final int MAX_RESUMES_PER_USER = 20;

  public record ResumeFile(Resource resource, String filename) {}

  private final ResumeRepository resumes;
  private final FileStorage storage;
  private final PdfTextExtractor extractor;

  public ResumeService(ResumeRepository resumes, FileStorage storage, PdfTextExtractor extractor) {
    this.resumes = resumes;
    this.storage = storage;
    this.extractor = extractor;
  }

  @Transactional(readOnly = true)
  public List<ResumeResponse> list(UUID userId) {
    Map<UUID, long[]> usage = new HashMap<>();
    for (Object[] row : resumes.usageByResume(userId)) {
      usage.put(
          (UUID) row[0], new long[] {((Number) row[1]).longValue(), ((Number) row[2]).longValue()});
    }
    return resumes.findByUserIdOrderByCreatedAtDesc(userId).stream()
        .map(r -> toResponse(r, usage.getOrDefault(r.getId(), new long[] {0, 0})))
        .toList();
  }

  @Transactional
  public ResumeResponse upload(UUID userId, MultipartFile file, String label) {
    if (file == null || file.isEmpty())
      throw new BadRequestException("Choose a PDF file to upload");
    if (file.getSize() > MAX_BYTES) throw new BadRequestException("The file is larger than 5 MB");
    if (resumes.countByUserId(userId) >= MAX_RESUMES_PER_USER) {
      throw new BadRequestException("You can keep up to " + MAX_RESUMES_PER_USER + " résumés");
    }
    byte[] bytes;
    try {
      bytes = file.getBytes();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    // Trust the bytes, not the declared content type or extension.
    if (!PdfTextExtractor.looksLikePdf(bytes))
      throw new BadRequestException("Only PDF files are accepted");

    String text = extractor.extract(bytes);
    String original = sanitizeFilename(file.getOriginalFilename());
    String cleanLabel = label == null || label.isBlank() ? stripExtension(original) : label.strip();
    if (cleanLabel.length() > 120) cleanLabel = cleanLabel.substring(0, 120);

    String key = storage.save(bytes, ".pdf");
    deleteFileOnRollback(key);
    Resume resume = new Resume(userId, cleanLabel, key, text, original, bytes.length);
    if (resumes.findFirstByUserIdAndIsDefaultTrue(userId).isEmpty()) resume.setDefault(true);
    return toResponse(resumes.save(resume), new long[] {0, 0});
  }

  @Transactional
  public ResumeResponse update(UUID userId, UUID id, UpdateResumeRequest req) {
    Resume resume = load(userId, id);
    if (req.label() != null) {
      if (req.label().isBlank()) throw new BadRequestException("label must not be blank");
      resume.setLabel(req.label().strip());
    }
    if (Boolean.TRUE.equals(req.isDefault()) && !resume.isDefault()) {
      resumes.clearDefault(userId);
      resume.setDefault(true);
    }
    return list(userId).stream().filter(r -> r.id().equals(id)).findFirst().orElseThrow();
  }

  @Transactional
  public void delete(UUID userId, UUID id) {
    Resume resume = load(userId, id);
    boolean wasDefault = resume.isDefault();
    resumes.delete(resume);
    resumes.flush();
    if (wasDefault) {
      resumes.findByUserIdOrderByCreatedAtDesc(userId).stream()
          .findFirst()
          .ifPresent(r -> r.setDefault(true));
    }
    // Remove the file only once the row is really gone.
    String key = resume.getFilePath();
    TransactionSynchronizationManager.registerSynchronization(
        new TransactionSynchronization() {
          @Override
          public void afterCommit() {
            storage.delete(key);
          }
        });
  }

  @Transactional(readOnly = true)
  public ResumeFile file(UUID userId, UUID id) {
    Resume r = load(userId, id);
    String name = r.getOriginalFilename() == null ? r.getLabel() + ".pdf" : r.getOriginalFilename();
    return new ResumeFile(storage.load(r.getFilePath()), name);
  }

  @Transactional(readOnly = true)
  public Resume load(UUID userId, UUID id) {
    return resumes
        .findByIdAndUserId(id, userId)
        .orElseThrow(() -> new NotFoundException("Résumé not found"));
  }

  @Transactional(readOnly = true)
  public boolean owns(UUID userId, UUID id) {
    return resumes.existsByIdAndUserId(id, userId);
  }

  @Transactional(readOnly = true)
  public UUID defaultResumeId(UUID userId) {
    return resumes.findFirstByUserIdAndIsDefaultTrue(userId).map(Resume::getId).orElse(null);
  }

  private void deleteFileOnRollback(String key) {
    TransactionSynchronizationManager.registerSynchronization(
        new TransactionSynchronization() {
          @Override
          public void afterCompletion(int status) {
            if (status != STATUS_COMMITTED) storage.delete(key);
          }
        });
  }

  private static ResumeResponse toResponse(Resume r, long[] usage) {
    return new ResumeResponse(
        r.getId(),
        r.getLabel(),
        r.getOriginalFilename(),
        r.getSizeBytes(),
        r.isDefault(),
        r.getExtractedText() != null && !r.getExtractedText().isBlank(),
        usage[0],
        usage[1],
        r.getCreatedAt());
  }

  /** Keeps a display name only: no directories, no control characters. */
  static String sanitizeFilename(String name) {
    if (name == null || name.isBlank()) return "resume.pdf";
    String base = name.replace('\\', '/');
    base = base.substring(base.lastIndexOf('/') + 1).replaceAll("[\\p{Cntrl}\"]", "").strip();
    if (base.isEmpty()) return "resume.pdf";
    return base.length() > 255 ? base.substring(base.length() - 255) : base;
  }

  private static String stripExtension(String name) {
    int dot = name.lastIndexOf('.');
    return dot > 0 ? name.substring(0, dot) : name;
  }
}
