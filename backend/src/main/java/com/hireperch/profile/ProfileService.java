package com.hireperch.profile;

import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
public class ProfileService {

  private final ProfileRepository profiles;
  private final JsonMapper json;

  public ProfileService(ProfileRepository profiles, JsonMapper json) {
    this.profiles = profiles;
    this.json = json;
  }

  /** An empty profile when the user has not saved one yet. */
  @Transactional(readOnly = true)
  public ProfileData get(UUID userId) {
    return profiles
        .findById(userId)
        .map(p -> json.readValue(p.getData(), ProfileData.class).normalized())
        .orElseGet(ProfileData::empty);
  }

  @Transactional
  public ProfileData save(UUID userId, ProfileData data) {
    ProfileData clean = data.normalized();
    String body = json.writeValueAsString(clean);
    profiles
        .findById(userId)
        .ifPresentOrElse(p -> p.setData(body), () -> profiles.save(new Profile(userId, body)));
    return clean;
  }
}
