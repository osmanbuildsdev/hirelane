package com.hireperch.demo;

import com.hireperch.resume.FileStorage;
import com.hireperch.resume.PdfTextExtractor;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds a demo account with 25 realistic applications for screenshots and trying HirePerch out.
 * Runs only with HIREPERCH_DEMO=true and only once (skips when the demo user exists). Companies are
 * fictional.
 */
@Component
@ConditionalOnProperty(name = "hireperch.demo.enabled", havingValue = "true")
class DemoDataLoader implements ApplicationRunner {

  static final String EMAIL = "demo@hireperch.dev";
  static final String PASSWORD = "hireperch-demo";

  private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);

  enum S {
    SAVED,
    APPLIED,
    INTERVIEW,
    OFFER,
    REJECTED,
    WITHDRAWN
  }

  /**
   * @param createdDaysAgo when it was saved
   * @param appliedDaysAgo null while still saved
   * @param interviewAfter days after applying that it moved to interview, or null
   * @param finalAfter days after applying that it reached its final status (offer, rejection,
   *     withdrawal), or null
   */
  record Seed(
      String company,
      String title,
      String source,
      S status,
      String workMode,
      String location,
      int createdDaysAgo,
      Integer appliedDaysAgo,
      Integer interviewAfter,
      Integer finalAfter,
      String description) {}

  private static final String JAVA_POSTING =
      """
      We are hiring a backend developer for our payments platform.

      What you will do
      - Build REST APIs with Java 21 and Spring Boot
      - Model data in PostgreSQL and keep queries fast
      - Ship with Docker and Kubernetes, publish events to Kafka

      What we look for
      - 2+ years with Java and Spring
      - Comfort with SQL and testing (JUnit, Testcontainers)
      - Experience in banking or payments is a plus
      """;

  private static final List<Seed> SEEDS =
      List.of(
          new Seed(
              "Kestrel Pay",
              "Backend Engineer (Java)",
              "LINKEDIN",
              S.SAVED,
              "REMOTE",
              "Istanbul",
              2,
              null,
              null,
              null,
              JAVA_POSTING),
          new Seed(
              "Oriel Health",
              "Full Stack Developer",
              "COMPANY_SITE",
              S.SAVED,
              "HYBRID",
              "Ankara",
              3,
              null,
              null,
              null,
              null),
          new Seed(
              "Parsel",
              "Junior Software Engineer",
              "KARIYER_NET",
              S.SAVED,
              "ONSITE",
              "Izmir",
              5,
              null,
              null,
              null,
              null),
          new Seed(
              "Fennel",
              "Platform Engineer",
              "YOUTHALL",
              S.SAVED,
              "ONSITE",
              "Istanbul",
              6,
              null,
              null,
              null,
              null),
          new Seed(
              "Tandem Bank",
              "Java Developer",
              "KARIYER_NET",
              S.APPLIED,
              "HYBRID",
              "Istanbul, Maslak",
              13,
              11,
              null,
              null,
              JAVA_POSTING),
          new Seed(
              "Northwind Labs",
              "Software Engineer II",
              "LINKEDIN",
              S.APPLIED,
              "REMOTE",
              "Remote, EU",
              10,
              9,
              null,
              null,
              null),
          new Seed(
              "Pinecrest Health",
              "Platform Engineer",
              "LINKEDIN",
              S.APPLIED,
              "REMOTE",
              "Remote",
              20,
              18,
              null,
              null,
              null),
          new Seed(
              "Sable Studio",
              "Frontend Engineer",
              "YOUTHALL",
              S.APPLIED,
              "HYBRID",
              "Istanbul",
              15,
              12,
              null,
              null,
              null),
          new Seed(
              "Orbit Retail",
              "Backend Developer",
              "KARIYER_NET",
              S.APPLIED,
              "ONSITE",
              "Istanbul",
              8,
              6,
              null,
              null,
              null),
          new Seed(
              "Granite Data",
              "Data Engineer",
              "LINKEDIN",
              S.APPLIED,
              "REMOTE",
              "Remote",
              6,
              5,
              null,
              null,
              null),
          new Seed(
              "Atlas Mobility",
              "Backend Developer",
              "TECHCAREER",
              S.APPLIED,
              "HYBRID",
              "Istanbul",
              5,
              4,
              null,
              null,
              null),
          new Seed(
              "Brightwater",
              "React Developer",
              "REFERRAL",
              S.APPLIED,
              "HYBRID",
              "Istanbul",
              3,
              2,
              null,
              null,
              null),
          new Seed(
              "Harbor Logistics",
              "Software Engineer",
              "COMPANY_SITE",
              S.APPLIED,
              "ONSITE",
              "Mersin",
              2,
              1,
              null,
              null,
              null),
          new Seed(
              "Verdant Energy",
              "Backend Engineer",
              "LINKEDIN",
              S.INTERVIEW,
              "HYBRID",
              "Istanbul",
              25,
              24,
              7,
              null,
              JAVA_POSTING),
          new Seed(
              "Mosaic Games",
              "Tools Engineer",
              "REFERRAL",
              S.INTERVIEW,
              "ONSITE",
              "Istanbul, Kadikoy",
              30,
              28,
              5,
              null,
              null),
          new Seed(
              "Lumen Docs",
              "Full Stack Engineer",
              "TECHCAREER",
              S.INTERVIEW,
              "REMOTE",
              "Remote",
              35,
              33,
              9,
              null,
              null),
          new Seed(
              "Cobalt Systems",
              "Software Engineer",
              "LINKEDIN",
              S.OFFER,
              "REMOTE",
              "Remote",
              40,
              38,
              6,
              20,
              null),
          new Seed(
              "Quill Analytics",
              "Data Platform Engineer",
              "LINKEDIN",
              S.REJECTED,
              "REMOTE",
              "Remote",
              45,
              44,
              null,
              10,
              null),
          new Seed(
              "Juniper Cloud",
              "Site Reliability Engineer",
              "LINKEDIN",
              S.REJECTED,
              "HYBRID",
              "Istanbul",
              60,
              58,
              null,
              14,
              null),
          new Seed(
              "Halcyon Bank",
              "Java Developer",
              "KARIYER_NET",
              S.REJECTED,
              "ONSITE",
              "Istanbul",
              70,
              69,
              null,
              5,
              null),
          new Seed(
              "Marble Games",
              "Gameplay Programmer",
              "COMPANY_SITE",
              S.REJECTED,
              "ONSITE",
              "Ankara",
              50,
              49,
              null,
              21,
              null),
          new Seed(
              "Tidewater Logistics",
              "Backend Developer",
              "TECHCAREER",
              S.REJECTED,
              "HYBRID",
              "Izmir",
              55,
              53,
              null,
              8,
              null),
          new Seed(
              "Nimbus Labs",
              "Software Engineer",
              "REFERRAL",
              S.REJECTED,
              "REMOTE",
              "Remote",
              40,
              39,
              4,
              12,
              null),
          new Seed(
              "Vector Ads",
              "Backend Engineer",
              "LINKEDIN",
              S.WITHDRAWN,
              "REMOTE",
              "Remote",
              65,
              63,
              null,
              30,
              null),
          new Seed(
              "Elmwood Insurance",
              "Java Developer",
              "KARIYER_NET",
              S.WITHDRAWN,
              "ONSITE",
              "Istanbul",
              75,
              74,
              7,
              15,
              null));

  private final JdbcClient jdbc;
  private final PasswordEncoder passwordEncoder;
  private final FileStorage storage;
  private final PdfTextExtractor extractor;
  private final Clock clock;

  DemoDataLoader(
      JdbcClient jdbc,
      PasswordEncoder passwordEncoder,
      FileStorage storage,
      PdfTextExtractor extractor,
      Clock clock) {
    this.jdbc = jdbc;
    this.passwordEncoder = passwordEncoder;
    this.storage = storage;
    this.extractor = extractor;
    this.clock = clock;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    boolean exists =
        jdbc.sql("select count(*) from users where email = :e")
                .param("e", EMAIL)
                .query(Long.class)
                .single()
            > 0;
    if (exists) return;

    Instant now = clock.instant();
    UUID userId = UUID.randomUUID();
    jdbc.sql(
            """
            insert into users (id, email, password_hash, full_name, locale, created_at, updated_at)
            values (:id, :email, :hash, 'Deniz Kaya', 'en', :now, :now)
            """)
        .param("id", userId)
        .param("email", EMAIL)
        .param("hash", passwordEncoder.encode(PASSWORD))
        .param("now", ts(now.minus(Duration.ofDays(80))))
        .update();
    jdbc.sql("insert into user_settings (user_id) values (:id)").param("id", userId).update();

    UUID resumeId = seedResume(userId, now);
    Map<S, Integer> positions = new EnumMap<>(S.class);
    for (Seed s : SEEDS)
      seedApplication(userId, resumeId, s, now, positions.merge(s.status(), 1, Integer::sum) - 1);

    log.warn(
        "Demo data created. Sign in as {} / {}. Never enable HIREPERCH_DEMO on a real server.",
        EMAIL,
        PASSWORD);
  }

  private void seedApplication(UUID userId, UUID resumeId, Seed s, Instant now, int position) {
    UUID companyId = UUID.randomUUID();
    jdbc.sql("insert into companies (id, user_id, name) values (:id, :u, :n)")
        .param("id", companyId)
        .param("u", userId)
        .param("n", s.company())
        .update();

    Instant created = now.minus(Duration.ofDays(s.createdDaysAgo())).minus(Duration.ofHours(3));
    Instant applied =
        s.appliedDaysAgo() == null ? null : now.minus(Duration.ofDays(s.appliedDaysAgo()));
    Instant interview =
        s.interviewAfter() == null ? null : applied.plus(Duration.ofDays(s.interviewAfter()));
    Instant fin = s.finalAfter() == null ? null : applied.plus(Duration.ofDays(s.finalAfter()));
    Instant last =
        fin != null ? fin : interview != null ? interview : applied != null ? applied : created;

    UUID appId = UUID.randomUUID();
    jdbc.sql(
            """
            insert into job_applications (id, user_id, company_id, title, job_url, source, status, board_position,
              work_mode, location, salary_min, salary_max, currency, description, resume_id, applied_at,
              last_activity_at, created_at, updated_at)
            values (:id, :u, :c, :title, :url, :source, :status, :pos, :mode, :loc, :smin, :smax, :cur, :descr,
              :resume, :applied, :last, :created, :last)
            """)
        .param("id", appId)
        .param("u", userId)
        .param("c", companyId)
        .param("title", s.title())
        .param("url", "https://jobs.example.com/" + slug(s.company()) + "/" + slug(s.title()))
        .param("source", s.source())
        .param("status", s.status().name())
        .param("pos", position)
        .param("mode", s.workMode())
        .param("loc", s.location())
        .param("smin", s.company().equals("Tandem Bank") ? 85_000 : null)
        .param("smax", s.company().equals("Tandem Bank") ? 110_000 : null)
        .param("cur", s.company().equals("Tandem Bank") ? "TRY" : null)
        .param("descr", s.description())
        .param("resume", applied == null ? null : resumeId)
        .param("applied", ts(applied))
        .param("last", ts(last))
        .param("created", ts(created))
        .update();

    event(appId, "CREATED", null, "SAVED", created);
    if (applied != null) event(appId, "STATUS_CHANGED", "SAVED", "APPLIED", applied);
    S previous = S.APPLIED;
    if (interview != null) {
      event(appId, "STATUS_CHANGED", "APPLIED", "INTERVIEW", interview);
      previous = S.INTERVIEW;
    }
    if (fin != null) event(appId, "STATUS_CHANGED", previous.name(), s.status().name(), fin);
  }

  private void event(UUID appId, String type, String from, String to, Instant at) {
    jdbc.sql(
            """
            insert into application_events (id, application_id, type, from_status, to_status, created_at)
            values (:id, :a, :type, :from, :to, :at)
            """)
        .param("id", UUID.randomUUID())
        .param("a", appId)
        .param("type", type)
        .param("from", from)
        .param("to", to)
        .param("at", ts(at))
        .update();
  }

  private UUID seedResume(UUID userId, Instant now) {
    byte[] pdf =
        pdf(
            "Deniz Kaya - Backend Engineer",
            "Istanbul | deniz@example.com",
            "",
            "Experience",
            "Software Engineer, Fintech startup (2024-2026)",
            "- Built payment APIs with Java 21 and Spring Boot",
            "- Designed PostgreSQL schemas and tuned slow queries",
            "- Containerised services with Docker, deployed with GitHub Actions",
            "Intern, Logistics company (2023)",
            "- Wrote integration tests with JUnit and Testcontainers",
            "",
            "Skills",
            "Java, Spring Boot, PostgreSQL, Docker, REST, Git, Linux, React (basic)");
    String key = storage.save(pdf, ".pdf");
    UUID id = UUID.randomUUID();
    jdbc.sql(
            """
            insert into resumes (id, user_id, label, file_path, extracted_text, is_default, original_filename,
              size_bytes, created_at)
            values (:id, :u, 'Backend CV v3', :key, :text, true, 'backend-cv-v3.pdf', :size, :at)
            """)
        .param("id", id)
        .param("u", userId)
        .param("key", key)
        .param("text", extractor.extract(pdf))
        .param("size", (long) pdf.length)
        .param("at", ts(now.minus(Duration.ofDays(78))))
        .update();
    return id;
  }

  private static byte[] pdf(String... lines) {
    try (PDDocument doc = new PDDocument();
        var out = new ByteArrayOutputStream()) {
      PDPage page = new PDPage();
      doc.addPage(page);
      try (var cs = new PDPageContentStream(doc, page)) {
        cs.beginText();
        cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
        cs.newLineAtOffset(56, 730);
        for (String line : lines) {
          cs.showText(line);
          cs.newLineAtOffset(0, -16);
        }
        cs.endText();
      }
      doc.save(out);
      return out.toByteArray();
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
  }

  private static Timestamp ts(Instant i) {
    return i == null ? null : Timestamp.from(i);
  }

  private static String slug(String s) {
    return s.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
  }
}
