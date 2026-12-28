package com.hireperch.ai;

import com.hireperch.ai.dto.AiStatus;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;

@Service
public class AiStatusService {

  private final AiProperties props;
  private final Environment env;
  private final ObjectProvider<ChatModel> chatModel;

  public AiStatusService(AiProperties props, Environment env, ObjectProvider<ChatModel> chatModel) {
    this.props = props;
    this.env = env;
    this.chatModel = chatModel;
  }

  public AiStatus status() {
    boolean enabled = props.enabled() && chatModel.getIfAvailable() != null;
    if (!enabled) return new AiStatus(false, "none", null, false);
    String provider = props.provider().toLowerCase();
    return new AiStatus(true, provider, modelName(provider), provider.equals("ollama"));
  }

  /** e.g. "ollama:llama3.1:8b"; stored with each result so old scores stay explainable. */
  public String modelId() {
    var s = status();
    return s.provider() + ":" + (s.model() == null ? "default" : s.model());
  }

  private String modelName(String provider) {
    String key =
        switch (provider) {
          case "ollama" -> "spring.ai.ollama.chat.options.model";
          case "google-genai" -> "spring.ai.google.genai.chat.options.model";
          case "openai" -> "spring.ai.openai.chat.options.model";
          default -> null;
        };
    return key == null ? null : env.getProperty(key);
  }
}
