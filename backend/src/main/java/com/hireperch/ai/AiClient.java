package com.hireperch.ai;

import com.hireperch.common.ServiceUnavailableException;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/**
 * Calls the configured model with a prompt template and parses structured output. Each attempt runs
 * on the AI executor with a timeout, and one retry follows a failure. Callers should not hold a
 * database transaction while this runs, because a local model can be slow.
 */
@Component
public class AiClient {

  private static final Logger log = LoggerFactory.getLogger(AiClient.class);
  private static final int ATTEMPTS = 2;

  private final AiProperties props;
  private final ObjectProvider<ChatModel> chatModel;
  private final ExecutorService executor;

  public AiClient(
      AiProperties props, ObjectProvider<ChatModel> chatModel, ExecutorService aiExecutor) {
    this.props = props;
    this.chatModel = chatModel;
    this.executor = aiExecutor;
  }

  /** Fails fast with a clear 503 when no provider is configured. */
  public void requireEnabled() {
    model();
  }

  /**
   * @param task short name for logs, e.g. "match"
   */
  public <T> T call(String task, Resource template, Map<String, Object> params, Class<T> type) {
    ChatModel model = model();
    Exception last = null;
    for (int attempt = 1; attempt <= ATTEMPTS; attempt++) {
      Future<T> call =
          executor.submit(() ->
              ChatClient.create(model)
                  .prompt()
                  .user(u -> u.text(template).params(params))
                  .call()
                  .entity(type));
      try {
        T r = call.get(props.timeout().toMillis(), TimeUnit.MILLISECONDS);
        if (r != null) return r;
      } catch (TimeoutException e) {
        call.cancel(true);
        last = e;
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new ServiceUnavailableException("AI request interrupted", "Try again.");
      } catch (Exception e) {
        last = e;
      }
      log.warn(
          "AI {} attempt {} failed: {}",
          task,
          attempt,
          last == null ? "empty response" : last.toString());
    }
    throw new ServiceUnavailableException(
        "AI provider did not respond",
        last instanceof TimeoutException
            ? "The model took longer than "
                + props.timeout().toSeconds()
                + " seconds. Try again or use a smaller model."
            : "The AI provider returned an error. Check that it is running and configured.");
  }

  /** Cuts model input to the configured limit to bound token use. */
  public String truncate(String s) {
    if (s == null) return "";
    String t = s.strip();
    return t.length() > props.maxInputChars() ? t.substring(0, props.maxInputChars()) : t;
  }

  private ChatModel model() {
    ChatModel model = chatModel.getIfAvailable();
    if (!props.enabled() || model == null) {
      throw new ServiceUnavailableException(
          "AI is turned off",
          "Set HIREPERCH_AI_PROVIDER to ollama, google-genai or openai to enable AI features.");
    }
    return model;
  }
}
