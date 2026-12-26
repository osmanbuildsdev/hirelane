package com.hireperch.user;

import com.hireperch.common.NotFoundException;
import com.hireperch.user.dto.MeResponse;
import com.hireperch.user.dto.SettingsDto;
import com.hireperch.user.dto.UpdateSettingsRequest;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

  private final UserRepository users;
  private final UserSettingsRepository settings;

  public UserService(UserRepository users, UserSettingsRepository settings) {
    this.users = users;
    this.settings = settings;
  }

  @Transactional(readOnly = true)
  public MeResponse me(UUID userId) {
    User user = users.findById(userId).orElseThrow(() -> new NotFoundException("User not found"));
    return toResponse(user, settingsFor(userId));
  }

  @Transactional
  public MeResponse updateSettings(UUID userId, UpdateSettingsRequest req) {
    User user = users.findById(userId).orElseThrow(() -> new NotFoundException("User not found"));
    UserSettings s = settingsFor(userId);
    if (req.fullName() != null) user.setFullName(req.fullName().strip());
    if (req.locale() != null) user.setLocale(req.locale());
    if (req.followUpDays() != null) s.setFollowUpDays(req.followUpDays());
    if (req.emailNotifications() != null) s.setEmailNotifications(req.emailNotifications());
    if (req.aiProvider() != null) s.setAiProvider(req.aiProvider());
    return toResponse(user, s);
  }

  private UserSettings settingsFor(UUID userId) {
    return settings.findById(userId).orElseGet(() -> settings.save(new UserSettings(userId)));
  }

  private static MeResponse toResponse(User u, UserSettings s) {
    return new MeResponse(
        u.getId(),
        u.getEmail(),
        u.getFullName(),
        u.getLocale(),
        u.getCreatedAt(),
        new SettingsDto(s.getFollowUpDays(), s.isEmailNotifications(), s.getAiProvider()));
  }
}
