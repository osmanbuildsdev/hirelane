package com.hireperch.profile;

import com.hireperch.common.CurrentUser;
import com.hireperch.profile.dto.BankAnswerRequest;
import com.hireperch.profile.dto.BankAnswerResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** The user's autofill profile and answer bank. */
@RestController
public class ProfileController {

  private final ProfileService profiles;
  private final BankAnswerService answers;

  public ProfileController(ProfileService profiles, BankAnswerService answers) {
    this.profiles = profiles;
    this.answers = answers;
  }

  @GetMapping("/api/v1/profile")
  public ProfileData get(@AuthenticationPrincipal Jwt jwt) {
    return profiles.get(CurrentUser.id(jwt));
  }

  /** Replaces the whole profile. */
  @PutMapping("/api/v1/profile")
  public ProfileData put(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ProfileData body) {
    return profiles.save(CurrentUser.id(jwt), body);
  }

  @GetMapping("/api/v1/answers")
  public List<BankAnswerResponse> listAnswers(@AuthenticationPrincipal Jwt jwt) {
    return answers.list(CurrentUser.id(jwt));
  }

  @PostMapping("/api/v1/answers")
  public ResponseEntity<BankAnswerResponse> createAnswer(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody BankAnswerRequest body) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(answers.create(CurrentUser.id(jwt), body));
  }

  @PutMapping("/api/v1/answers/{id}")
  public BankAnswerResponse updateAnswer(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID id,
      @Valid @RequestBody BankAnswerRequest body) {
    return answers.update(CurrentUser.id(jwt), id, body);
  }

  @DeleteMapping("/api/v1/answers/{id}")
  public ResponseEntity<Void> deleteAnswer(
      @AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
    answers.delete(CurrentUser.id(jwt), id);
    return ResponseEntity.noContent().build();
  }
}
