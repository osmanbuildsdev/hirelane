package com.hireperch.profile;

import com.hireperch.common.BadRequestException;
import com.hireperch.common.NotFoundException;
import com.hireperch.profile.dto.BankAnswerRequest;
import com.hireperch.profile.dto.BankAnswerResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BankAnswerService {

  /** The whole bank goes into one prompt, so it stays small. */
  static final int MAX_PER_USER = 30;

  private final BankAnswerRepository answers;

  public BankAnswerService(BankAnswerRepository answers) {
    this.answers = answers;
  }

  @Transactional(readOnly = true)
  public List<BankAnswerResponse> list(UUID userId) {
    return answers.findByUserIdOrderByCreatedAtAsc(userId).stream()
        .map(BankAnswerResponse::from)
        .toList();
  }

  @Transactional
  public BankAnswerResponse create(UUID userId, BankAnswerRequest req) {
    if (answers.countByUserId(userId) >= MAX_PER_USER) {
      throw new BadRequestException("You can keep up to " + MAX_PER_USER + " answers");
    }
    return BankAnswerResponse.from(
        answers.save(new BankAnswer(userId, req.question().strip(), req.answer().strip())));
  }

  @Transactional
  public BankAnswerResponse update(UUID userId, UUID id, BankAnswerRequest req) {
    BankAnswer a = load(userId, id);
    a.setQuestion(req.question().strip());
    a.setAnswer(req.answer().strip());
    return BankAnswerResponse.from(answers.saveAndFlush(a));
  }

  @Transactional
  public void delete(UUID userId, UUID id) {
    answers.delete(load(userId, id));
  }

  private BankAnswer load(UUID userId, UUID id) {
    return answers
        .findByIdAndUserId(id, userId)
        .orElseThrow(() -> new NotFoundException("Answer not found"));
  }
}
