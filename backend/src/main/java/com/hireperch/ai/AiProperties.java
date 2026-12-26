package com.hireperch.ai;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param provider ollama | google-genai | openai | none (mirrors spring.ai.model.chat)
 * @param timeout per attempt; one retry follows a failure
 * @param maxInputChars résumé and posting are each cut to this length to bound token use
 */
@ConfigurationProperties("hireperch.ai")
public record AiProperties(String provider, Duration timeout, int maxInputChars) {

  public boolean enabled() {
    return provider != null && !provider.isBlank() && !provider.equalsIgnoreCase("none");
  }
}
