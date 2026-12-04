package com.hirelane.autofill;

import static org.assertj.core.api.Assertions.assertThat;

import com.hirelane.ai.KeywordExtractor;
import com.hirelane.autofill.dto.AnswerDrafts;
import com.hirelane.autofill.dto.AnswerDrafts.Draft;
import com.hirelane.autofill.dto.AutofillRequest.Question;
import com.hirelane.autofill.dto.AutofillResponse.Answer;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AutofillSanitizeTest {

  final KeywordExtractor keywords = new KeywordExtractor();
  final UUID bankId = UUID.randomUUID();

  List<Answer> run(List<Draft> drafts, List<Question> questions, String sources) {
    return AutofillService.sanitize(
        new AnswerDrafts(drafts),
        questions,
        Map.of("B1", bankId),
        keywords.extract(sources),
        keywords::extract);
  }

  static Question text(String id, Integer max) {
    return new Question(id, "Why us?", "textarea", max, null);
  }

  @Test
  void keepsAGroundedAnswerAndMapsBankRefs() {
    var out =
        run(
            List.of(new Draft("q1", "  I build Java services.  ", "HIGH", List.of("b1", "B9"))),
            List.of(text("q1", null)),
            "Java developer");
    assertThat(out)
        .containsExactly(new Answer("q1", "I build Java services.", "high", List.of(bankId)));
  }

  @Test
  void flagsTechnologyThatIsInNoSource() {
    var out =
        run(
            List.of(new Draft("q1", "I ran Kubernetes clusters in production.", "high", null)),
            List.of(text("q1", null)),
            "Java developer, Spring Boot");
    assertThat(out.getFirst().confidence()).isEqualTo("low");
  }

  @Test
  void answersEveryQuestionInOrderAndIgnoresExtras() {
    var out =
        run(
            List.of(
                new Draft("other", "x", "high", null), new Draft("q2", "Second", "medium", null)),
            List.of(text("q1", null), text("q2", null)),
            "");
    assertThat(out).extracting(Answer::id).containsExactly("q1", "q2");
    assertThat(out.getFirst()).isEqualTo(new Answer("q1", "", "low", List.of()));
    assertThat(out.get(1).answer()).isEqualTo("Second");
  }

  @Test
  void keepsOptionAnswersToTheAllowedValues() {
    var q = new Question("q1", "Will you relocate?", "select", null, List.of("Yes", "No"));
    assertThat(run(List.of(new Draft("q1", "yes.", "high", null)), List.of(q), "").getFirst())
        .extracting(Answer::answer, Answer::confidence)
        .containsExactly("Yes", "high");
    assertThat(run(List.of(new Draft("q1", "Maybe", "high", null)), List.of(q), "").getFirst())
        .extracting(Answer::answer, Answer::confidence)
        .containsExactly("", "low");
  }

  @Test
  void respectsMaxLengthAtAWordBoundary() {
    String longText = "word ".repeat(100).strip();
    var out = run(List.of(new Draft("q1", longText, "high", null)), List.of(text("q1", 52)), "");
    assertThat(out.getFirst().answer())
        .hasSizeLessThanOrEqualTo(52)
        .doesNotEndWith(" ")
        .endsWith("word");
  }

  @Test
  void survivesAnEmptyModelReply() {
    var out =
        AutofillService.sanitize(
            new AnswerDrafts(null), List.of(text("q1", null)), Map.of(), Set.of(), s -> Set.of());
    assertThat(out).containsExactly(new Answer("q1", "", "low", List.of()));
  }

  @Test
  void formatsQuestionsOnOneLineEach() {
    String s =
        AutofillService.formatQuestions(
            List.of(new Question("q1", "Why\n  us?", null, 300, List.of("A", "B"))));
    assertThat(s)
        .isEqualTo(
            "- id: q1\n  type: text\n  maxLength: 300\n  options: A | B\n  question: Why us?");
  }
}
