package com.hireperch.config;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import org.apache.commons.logging.Log;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.logging.DeferredLogFactory;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.util.StringUtils;

/**
 * Keeps servers configured before the rename from Hirelane working: every HIRELANE_* variable is
 * read as its HIREPERCH_* counterpart unless that one is set, and a warning names the old ones. To
 * be removed after one release.
 */
public class LegacyEnvironment implements EnvironmentPostProcessor, Ordered {

  static final String OLD_PREFIX = "HIRELANE_";
  static final String NEW_PREFIX = "HIREPERCH_";

  /** Old names docker-compose.yml found in .env and already translated, separated by spaces. */
  static final String TRANSLATED_BY_COMPOSE = "HIREPERCH_LEGACY_ENV";

  /** The suffix makes Spring Boot bind this source like real environment variables. */
  private static final String SOURCE = "legacy-systemEnvironment";

  private final Log log;

  public LegacyEnvironment(DeferredLogFactory logs) {
    this.log = logs.getLog(LegacyEnvironment.class);
  }

  @Override
  public void postProcessEnvironment(
      ConfigurableEnvironment environment, SpringApplication application) {
    Map<String, Object> env = environment.getSystemEnvironment();
    Map<String, Object> translated = new TreeMap<>();
    var oldNames = new TreeSet<String>();
    env.forEach((name, value) -> {
      if (!name.startsWith(OLD_PREFIX) || !hasText(value)) return;
      oldNames.add(name);
      String newName = NEW_PREFIX + name.substring(OLD_PREFIX.length());
      if (!hasText(env.get(newName))) translated.put(newName, value);
    });
    if (!translated.isEmpty()) {
      environment
          .getPropertySources()
          .addBefore(
              StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME,
              new SystemEnvironmentPropertySource(SOURCE, translated));
    }
    if (env.get(TRANSLATED_BY_COMPOSE) instanceof String names) {
      oldNames.addAll(List.of(StringUtils.tokenizeToStringArray(names, " ")));
    }
    if (!oldNames.isEmpty()) {
      log.warn(
          "Hirelane is now HirePerch. Rename these environment variables from HIRELANE_* to"
              + " HIREPERCH_*; the old names stop working in the next release: "
              + String.join(", ", oldNames));
    }
  }

  private static boolean hasText(Object value) {
    return value != null && StringUtils.hasText(value.toString());
  }

  /** Before application.yml is loaded. */
  @Override
  public int getOrder() {
    return Ordered.HIGHEST_PRECEDENCE + 8;
  }
}
