package com.hireperch.auth;

import com.hireperch.auth.dto.LoginRequest;
import com.hireperch.auth.dto.RegisterRequest;
import com.hireperch.auth.dto.TokenResponse;
import com.hireperch.common.ConflictException;
import com.hireperch.common.UnauthorizedException;
import com.hireperch.config.JwtProperties;
import com.hireperch.user.User;
import com.hireperch.user.UserRepository;
import com.hireperch.user.UserSettings;
import com.hireperch.user.UserSettingsRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

  private static final Logger log = LoggerFactory.getLogger(AuthService.class);
  private static final String INVALID_CREDENTIALS = "Invalid email or password";

  private final UserRepository users;
  private final UserSettingsRepository settings;
  private final RefreshTokenRepository refreshTokens;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;
  private final JwtProperties props;
  private final Clock clock;
  private final String dummyHash;

  public AuthService(
      UserRepository users,
      UserSettingsRepository settings,
      RefreshTokenRepository refreshTokens,
      PasswordEncoder passwordEncoder,
      JwtService jwtService,
      JwtProperties props,
      Clock clock) {
    this.users = users;
    this.settings = settings;
    this.refreshTokens = refreshTokens;
    this.passwordEncoder = passwordEncoder;
    this.jwtService = jwtService;
    this.props = props;
    this.clock = clock;
    // Used to keep login timing equal whether or not the email exists.
    this.dummyHash = passwordEncoder.encode("timing-equalizer");
  }

  @Transactional
  public TokenResponse register(RegisterRequest req) {
    String email = normalize(req.email());
    if (users.existsByEmailIgnoreCase(email)) {
      throw new ConflictException("An account with this email already exists");
    }
    String fullName = req.fullName() == null ? null : req.fullName().strip();
    User user =
        users.save(new User(email, passwordEncoder.encode(req.password()), fullName, req.locale()));
    settings.save(new UserSettings(user.getId()));
    return issueTokens(user);
  }

  @Transactional
  public TokenResponse login(LoginRequest req) {
    Optional<User> user = users.findByEmailIgnoreCase(normalize(req.email()));
    String hash = user.map(User::getPasswordHash).orElse(dummyHash);
    boolean matches = passwordEncoder.matches(req.password(), hash);
    if (user.isEmpty() || !matches) {
      throw new UnauthorizedException(INVALID_CREDENTIALS);
    }
    return issueTokens(user.get());
  }

  /**
   * Rotates the refresh token. Presenting a token that was already rotated means it leaked, so
   * every session of that user is revoked.
   */
  @Transactional(noRollbackFor = UnauthorizedException.class)
  public TokenResponse refresh(String rawToken) {
    RefreshToken current =
        refreshTokens
            .findByTokenHash(TokenHasher.sha256(rawToken))
            .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));
    if (current.isRevoked()) {
      log.warn(
          "Refresh token reuse detected; revoking all sessions for user {}", current.getUserId());
      refreshTokens.revokeAllForUser(current.getUserId());
      throw new UnauthorizedException("Invalid refresh token");
    }
    if (!current.isUsable(clock.instant())) {
      throw new UnauthorizedException("Refresh token expired");
    }
    current.revoke();
    User user =
        users
            .findById(current.getUserId())
            .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));
    return issueTokens(user);
  }

  @Transactional
  public void logout(String rawToken) {
    refreshTokens.findByTokenHash(TokenHasher.sha256(rawToken)).ifPresent(RefreshToken::revoke);
  }

  /**
   * New access and refresh tokens for a user who proved who they are (password or pairing code).
   */
  TokenResponse issueTokens(User user) {
    String raw = TokenHasher.newToken();
    Instant expiresAt = clock.instant().plus(props.refreshTokenTtl());
    refreshTokens.save(new RefreshToken(user.getId(), TokenHasher.sha256(raw), expiresAt));
    return new TokenResponse(
        jwtService.issueAccessToken(user), raw, "Bearer", jwtService.accessTokenTtlSeconds());
  }

  private static String normalize(String email) {
    return email.strip().toLowerCase(Locale.ROOT);
  }
}
