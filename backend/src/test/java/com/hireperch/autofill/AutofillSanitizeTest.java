package com.hireperch.autofill;

import static org.assertj.core.api.Assertions.assertThat;

import com.hireperch.ai.KeywordExtractor;
import com.hireperch.autofill.dto.AutofillRequest.Question;
import com.hireperch.autofill.dto.AutofillResponse.Answer;
import com.hireperch.autofill.dto.OneAnswer;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AutofillSanitizeTest {

  final KeywordExtractor keywords = new KeywordExtractor();
  final UUID bankId = UUID.randomUUID();

  Answer run(Question q, OneAnswer raw, String sources) {
    return AutofillService.clean(
        q, raw, Map.of("B1", bankId), keywords.extract(sources), sources, keywords::extract);
  }

  static Question text(Integer max) {
    return new Question("q1", "Why us?", "textarea", max, null);
  }

  @Test
  void keepsAGroundedAnswerAndMapsBankRefs() {
    var out =
        run(
            text(null),
            new OneAnswer("  I build Java services.  ", "HIGH", List.of("b1", "B9")),
            "Java developer");
    assertThat(out).isEqualTo(new Answer("q1", "I build Java services.", "high", List.of(bankId)));
  }

  @Test
  void flagsTechnologyThatIsInNoSource() {
    var out =
        run(
            text(null),
            new OneAnswer("I ran Kubernetes clusters in production.", "high", null),
            "Java, Spring Boot");
    assertThat(out.confidence()).isEqualTo("low");
  }

  @Test
  void removesAShortAnswerWithAMadeUpNumber() {
    var grad =
        new Question("grad", "What is your anticipated graduation date?", "text", null, null);
    assertThat(run(grad, new OneAnswer("2025-06", "high", null), "ITU 2017 2021").answer())
        .isEmpty();
    assertThat(run(grad, new OneAnswer("2021", "high", null), "ITU 2017 2021").answer())
        .isEqualTo("2021");
    // a long answer is kept but flagged
    var long1 =
        run(
            text(null),
            new OneAnswer(
                "I have led a team of 12 engineers for many years at Acme Corp.", "high", null),
            "Acme");
    assertThat(long1.confidence()).isEqualTo("low");
    assertThat(long1.answer()).isNotEmpty();
  }

  @Test
  void numbersFromTheQuestionAreAllowed() {
    var q = new Question("p", "In 2-3 sentences, describe a project", "textarea", null, null);
    assertThat(
            run(q, new OneAnswer("In 2 sentences: I built payments.", "high", null), "payments")
                .confidence())
        .isEqualTo("high");
  }

  @Test
  void keepsOptionAnswersToTheAllowedValues() {
    var q = new Question("q1", "Will you relocate?", "select", null, List.of("Yes", "No"));
    assertThat(run(q, new OneAnswer("yes.", "high", null), ""))
        .extracting(Answer::answer, Answer::confidence)
        .containsExactly("Yes", "high");
    assertThat(run(q, new OneAnswer("Maybe", "high", null), ""))
        .extracting(Answer::answer, Answer::confidence)
        .containsExactly("", "low");
  }

  @Test
  void respectsMaxLengthAtAWordBoundary() {
    String longText = "word ".repeat(100).strip();
    var out = run(text(52), new OneAnswer(longText, "high", null), "");
    assertThat(out.answer()).hasSizeLessThanOrEqualTo(52).doesNotEndWith(" ").endsWith("word");
  }

  @Test
  void survivesAnEmptyModelReply() {
    assertThat(run(text(null), null, "")).isEqualTo(new Answer("q1", "", "low", List.of()));
    assertThat(run(text(null), new OneAnswer(null, null, null), ""))
        .isEqualTo(new Answer("q1", "", "low", List.of()));
  }

  @Test
  void leavesSourceAndLegalQuestionsToTheUser() {
    assertThat(AutofillService.leftToUser("How did you hear about Realm?")).isTrue();
    assertThat(AutofillService.leftToUser("Bu ilanı nereden duydunuz?")).isTrue();
    assertThat(
            AutofillService.leftToUser(
                "Are you legally authorized to work in United States without sponsorship?"))
        .isTrue();
    assertThat(
            AutofillService.leftToUser(
                "Do you now or in the future require sponsorship for employment visa status?"))
        .isTrue();
    assertThat(AutofillService.leftToUser("Çalışma izniniz var mı?")).isTrue();
    assertThat(AutofillService.leftToUser("Why do you want to work at Realm?")).isFalse();
    assertThat(AutofillService.leftToUser("Describe a project from your resume")).isFalse();
  }

  @Test
  void answersInTheQuestionsLanguageUnlessTheProfileSaysOtherwise() {
    assertThat(
            AutofillService.languageFor("Why do you want to work here? Is it interesting?", null))
        .isEqualTo("English");
    assertThat(AutofillService.languageFor("What is your anticipated graduation date?", null))
        .isEqualTo("English");
    assertThat(AutofillService.languageFor("Neden bu şirkette çalışmak istiyorsun?", null))
        .isEqualTo("Turkish");
    assertThat(AutofillService.languageFor("Kendinizden bahseder misiniz", null))
        .isEqualTo("Turkish");
    assertThat(AutofillService.languageFor("Neden bu şirket?", "en")).isEqualTo("English");
    assertThat(AutofillService.languageFor("Why us?", "tr")).isEqualTo("Turkish");
  }

  @Test
  void spotsTheTargetCompanyPresentedAsAPastEmployer() {
    String mine = "Backend developer at Kestrel Pay. Kafka, PostgreSQL.";
    assertThat(
            AutofillService.claimsPastWork(
                "At Northwind Labs, I led the payment system.", "Northwind Labs", mine))
        .isTrue();
    assertThat(
            AutofillService.claimsPastWork(
                "I built a Kafka pipeline for Northwind Labs.", "Northwind Labs", mine))
        .isTrue();
    assertThat(
            AutofillService.claimsPastWork(
                "I want to work at Northwind Labs because I like logistics.",
                "Northwind Labs",
                mine))
        .isFalse();
    assertThat(
            AutofillService.claimsPastWork(
                "At Kestrel Pay, I led the payment system.", "Kestrel Pay", mine))
        .as("a company the candidate really worked at")
        .isFalse();
    assertThat(AutofillService.claimsPastWork("At Acme, I led it.", null, mine)).isFalse();
  }

  @Test
  void spotsACopiedBankAnswer() {
    var bank = List.of("I like product teams.\nThey ship.");
    assertThat(AutofillService.copiesBank("  i like product teams. They ship. ", bank)).isTrue();
    assertThat(AutofillService.copiesBank("I like product teams like yours at Acme.", bank))
        .isFalse();
  }

  @Test
  void spotsAnEnglishAnswerWrittenInTurkish() {
    assertThat(
            AutofillService.wrongLanguage(
                "Ödeme sistemleri geliştiriyorum, çok seviyorum.", "English"))
        .isTrue();
    assertThat(AutofillService.wrongLanguage("I build payment systems in İstanbul.", "English"))
        .isFalse();
    assertThat(AutofillService.wrongLanguage("Ödeme sistemleri geliştiriyorum.", "Turkish"))
        .isFalse();
  }

  @Test
  void tellsTheModelTheShapeOfTheAnswer() {
    assertThat(
            AutofillService.constraintFor(
                new Question("a", "x", "select", null, List.of("Yes", "No"))))
        .isEqualTo("Choose exactly one of these options and copy it verbatim: Yes | No");
    assertThat(AutofillService.constraintFor(new Question("a", "x", "text", 50, null)))
        .isEqualTo("At most 50 characters.");
    assertThat(AutofillService.constraintFor(new Question("a", "x", "textarea", 1000, null)))
        .isEqualTo("Two to four sentences. At most 1000 characters.");
  }
}
