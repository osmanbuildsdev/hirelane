package com.hireperch.user;

import com.hireperch.common.CurrentUser;
import com.hireperch.user.dto.MeResponse;
import com.hireperch.user.dto.UpdateSettingsRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
public class MeController {

  private final UserService userService;

  public MeController(UserService userService) {
    this.userService = userService;
  }

  @GetMapping
  public MeResponse me(@AuthenticationPrincipal Jwt jwt) {
    return userService.me(CurrentUser.id(jwt));
  }

  @PatchMapping("/settings")
  public MeResponse updateSettings(
      @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateSettingsRequest request) {
    return userService.updateSettings(CurrentUser.id(jwt), request);
  }
}
