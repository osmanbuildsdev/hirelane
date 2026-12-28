package com.hireperch.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.Map;
import org.apache.commons.logging.Log;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;

class LegacyEnvironmentTest {

  private final Log log = mock(Log.class);

  private StandardEnvironment process(Map<String, Object> variables) {
    var environment =
        new StandardEnvironment() {
          @Override
          public Map<String, Object> getSystemEnvironment() {
            return variables;
          }
        };
    environment
        .getPropertySources()
        .replace(
            StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
            new SystemEnvironmentPropertySource(
                StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME, variables));
    new LegacyEnvironment(destination -> log).postProcessEnvironment(environment, null);
    return environment;
  }

  @Test
  void readsOldNamesAndWarns() {
    var env = process(Map.of("HIRELANE_AI_PROVIDER", "ollama", "HIRELANE_REMINDERS_CRON", "-"));

    assertThat(env.resolvePlaceholders("${HIREPERCH_AI_PROVIDER:none}")).isEqualTo("ollama");
    assertThat(Binder.get(env).bind("hireperch.reminders.cron", String.class).get()).isEqualTo("-");
    verify(log).warn(contains("HIRELANE_AI_PROVIDER, HIRELANE_REMINDERS_CRON"));
  }

  @Test
  void newNamesWinUnlessBlank() {
    var env =
        process(
            Map.of(
                "HIRELANE_AI_PROVIDER", "ollama",
                "HIREPERCH_AI_PROVIDER", "openai",
                "HIRELANE_AI_MODEL", "qwen2.5:3b",
                "HIREPERCH_AI_MODEL", ""));

    assertThat(env.getProperty("HIREPERCH_AI_PROVIDER")).isEqualTo("openai");
    assertThat(env.getProperty("HIREPERCH_AI_MODEL")).isEqualTo("qwen2.5:3b");
  }

  @Test
  void warnsAboutNamesComposeTranslated() {
    process(Map.of("HIREPERCH_LEGACY_ENV", " HIRELANE_JWT_SECRET  HIRELANE_PORT "));

    verify(log).warn(contains("HIRELANE_JWT_SECRET, HIRELANE_PORT"));
  }

  @Test
  void staysQuietWithoutOldNames() {
    process(Map.of("HIREPERCH_DEMO", "true", "HIRELANE_DEMO", "", "HIREPERCH_LEGACY_ENV", "  "));

    verify(log, never()).warn(any());
  }
}
