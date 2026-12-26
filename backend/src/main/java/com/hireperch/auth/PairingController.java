package com.hireperch.auth;

import com.hireperch.auth.dto.PairRequest;
import com.hireperch.auth.dto.PairResponse;
import com.hireperch.auth.dto.PairingCodeResponse;
import com.hireperch.common.CurrentUser;
import com.hireperch.common.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Signs the browser extension in with a one-time code instead of a password. */
@RestController
public class PairingController {

  private static final Duration WINDOW = Duration.ofMinutes(10);

  private final PairingService pairing;
  private final RateLimiter rateLimiter;

  public PairingController(PairingService pairing, RateLimiter rateLimiter) {
    this.pairing = pairing;
    this.rateLimiter = rateLimiter;
  }

  /** Signed in: a new code for this account; any earlier code stops working. */
  @PostMapping("/api/v1/extension/pairing-codes")
  @ResponseStatus(HttpStatus.CREATED)
  public PairingCodeResponse create(@AuthenticationPrincipal Jwt jwt) {
    UUID userId = CurrentUser.id(jwt);
    rateLimiter.check("pairing-create:" + userId, 10, WINDOW);
    return pairing.create(userId);
  }

  /** Public: the extension trades a code for tokens. Tight limit, since codes are short. */
  @PostMapping("/api/v1/extension/pair")
  public PairResponse pair(@Valid @RequestBody PairRequest request, HttpServletRequest http) {
    rateLimiter.check("pair-ip:" + http.getRemoteAddr(), 10, WINDOW);
    return pairing.pair(request.code());
  }
}
