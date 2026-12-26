package com.hireperch.auth;

import com.hireperch.auth.dto.LoginRequest;
import com.hireperch.auth.dto.RefreshRequest;
import com.hireperch.auth.dto.RegisterRequest;
import com.hireperch.auth.dto.TokenResponse;
import com.hireperch.common.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

  private static final Duration WINDOW = Duration.ofMinutes(5);

  private final AuthService authService;
  private final RateLimiter rateLimiter;

  public AuthController(AuthService authService, RateLimiter rateLimiter) {
    this.authService = authService;
    this.rateLimiter = rateLimiter;
  }

  @PostMapping("/register")
  @ResponseStatus(HttpStatus.CREATED)
  public TokenResponse register(
      @Valid @RequestBody RegisterRequest request, HttpServletRequest http) {
    rateLimiter.check("register:" + http.getRemoteAddr(), 10, WINDOW);
    return authService.register(request);
  }

  @PostMapping("/login")
  public TokenResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
    // Per account (slows password guessing) and per address (slows spraying many accounts).
    rateLimiter.check("login:" + request.email().strip().toLowerCase(Locale.ROOT), 10, WINDOW);
    rateLimiter.check("login-ip:" + http.getRemoteAddr(), 30, WINDOW);
    return authService.login(request);
  }

  @PostMapping("/refresh")
  public TokenResponse refresh(@Valid @RequestBody RefreshRequest request) {
    return authService.refresh(request.refreshToken());
  }

  @PostMapping("/logout")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void logout(@Valid @RequestBody RefreshRequest request) {
    authService.logout(request.refreshToken());
  }
}
