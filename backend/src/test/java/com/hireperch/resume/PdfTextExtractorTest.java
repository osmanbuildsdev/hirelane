package com.hireperch.resume;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hireperch.common.BadRequestException;
import com.hireperch.support.TestPdfs;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class PdfTextExtractorTest {

  final PdfTextExtractor extractor = new PdfTextExtractor();

  @Test
  void extractsText() {
    byte[] pdf = TestPdfs.withText("Deniz Kaya", "Backend Engineer - Java, Spring Boot");
    assertThat(PdfTextExtractor.looksLikePdf(pdf)).isTrue();
    assertThat(extractor.extract(pdf)).contains("Deniz Kaya").contains("Spring Boot");
  }

  @Test
  void rejectsNonPdf() {
    byte[] fake = "%PDF- not really".getBytes(StandardCharsets.UTF_8);
    assertThat(PdfTextExtractor.looksLikePdf("<html>".getBytes(StandardCharsets.UTF_8))).isFalse();
    assertThatThrownBy(() -> extractor.extract(fake)).isInstanceOf(BadRequestException.class);
  }

  @Test
  void sanitizesDisplayFilename() {
    assertThat(ResumeService.sanitizeFilename("C:\\Users\\x\\..\\cv \"v3\".pdf"))
        .isEqualTo("cv v3.pdf");
    assertThat(ResumeService.sanitizeFilename("../../etc/passwd")).isEqualTo("passwd");
    assertThat(ResumeService.sanitizeFilename(null)).isEqualTo("resume.pdf");
  }
}
