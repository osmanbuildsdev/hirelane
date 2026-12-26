package com.hireperch.capture;

import static org.assertj.core.api.Assertions.assertThat;

import com.hireperch.application.Source;
import org.junit.jupiter.api.Test;

class JobUrlsTest {

  @Test
  void stripsTrackingFragmentAndTrailingSlash() {
    assertThat(
            JobUrls.normalize(
                "HTTPS://www.LinkedIn.com/jobs/view/4012345/?trk=public_jobs&refId=abc&utm_source=x#apply"))
        .isEqualTo("https://www.linkedin.com/jobs/view/4012345");
    assertThat(JobUrls.normalize("https://example.com/careers?id=42&utm_medium=mail"))
        .isEqualTo("https://example.com/careers?id=42");
  }

  @Test
  void keepsMeaningfulPathCase() {
    assertThat(JobUrls.normalize("https://jobs.example.com/Job/ABC-123"))
        .isEqualTo("https://jobs.example.com/Job/ABC-123");
  }

  @Test
  void infersSourceFromHost() {
    assertThat(JobUrls.sourceFor("https://www.linkedin.com/jobs/view/1"))
        .isEqualTo(Source.LINKEDIN);
    assertThat(JobUrls.sourceFor("https://www.kariyer.net/is-ilani/x-123"))
        .isEqualTo(Source.KARIYER_NET);
    assertThat(JobUrls.sourceFor("https://www.techcareer.net/jobs/1")).isEqualTo(Source.TECHCAREER);
    assertThat(JobUrls.sourceFor("https://tr.indeed.com/viewjob?jk=1")).isEqualTo(Source.INDEED);
    assertThat(JobUrls.sourceFor("https://careers.acme.com/1")).isEqualTo(Source.COMPANY_SITE);
  }
}
