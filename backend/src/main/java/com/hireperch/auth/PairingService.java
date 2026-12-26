package com.hireperch.auth;

import com.hireperch.auth.dto.PairResponse;
import com.hireperch.auth.dto.PairingCodeResponse;
import com.hireperch.common.UnauthorizedException;
import com.hireperch.user.User;
import com.hireperch.user.UserRepository;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Connects the browser extension with a short code shown in the web app, so the user never types a
 * password into the extension. A code is six digits, works once, expires after ten minutes, and a
 * new one replaces the old. Redeeming is rate limited by the controller, which keeps guessing a
 * live code impractical.
 */
@Service
public class PairingService {

  static final Duration TTL = Duration.ofMinutes(10);
  private static final SecureRandom RANDOM = new SecureRandom();
  private static final String INVALID =
      "This code is wrong or has expired. Create a new one in HirePerch.";

  private final PairingCodeRepository codes;
  private final UserRepository users;
  private final AuthService auth;
  private final Clock clock;

  public PairingService(
      PairingCodeRepository codes, UserRepository users, AuthService auth, Clock clock) {
    this.codes = codes;
    this.users = users;
    this.auth = auth;
    this.clock = clock;
  }

  @Transactional
  public PairingCodeResponse create(UUID userId) {
    codes.deleteByUserId(userId);
    Instant now = clock.instant();
    String code;
    do {
      code = "%06d".formatted(RANDOM.nextInt(1_000_000));
    } while (live(TokenHasher.sha256(code), now) != null);
    PairingCode saved =
        codes.save(new PairingCode(userId, TokenHasher.sha256(code), now, now.plus(TTL)));
    return new PairingCodeResponse(code, saved.getExpiresAt());
  }

  @Transactional
  public PairResponse pair(String rawCode) {
    String code = normalize(rawCode);
    if (code.length() != 6) throw new UnauthorizedException(INVALID);
    Instant now = clock.instant();
    PairingCode match = live(TokenHasher.sha256(code), now);
    if (match == null) throw new UnauthorizedException(INVALID);
    match.use(now);
    User user =
        users.findById(match.getUserId()).orElseThrow(() -> new UnauthorizedException(INVALID));
    var tokens = auth.issueTokens(user);
    return new PairResponse(
        user.getEmail(),
        tokens.accessToken(),
        tokens.refreshToken(),
        tokens.tokenType(),
        tokens.expiresIn());
  }

  private PairingCode live(String hash, Instant now) {
    return codes.findByCodeHash(hash).stream()
        .filter(c -> c.isUsable(now))
        .findFirst()
        .orElse(null);
  }

  /** "123 456" and "123-456" are the same code as "123456". */
  static String normalize(String raw) {
    return raw == null ? "" : raw.replaceAll("[\\s-]", "");
  }
}
