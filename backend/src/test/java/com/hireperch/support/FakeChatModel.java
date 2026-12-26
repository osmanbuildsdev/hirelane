package com.hireperch.support;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

/** Deterministic stand-in for an LLM. Counts calls so tests can check caching. */
public class FakeChatModel implements ChatModel {

  public final AtomicInteger calls = new AtomicInteger();
  public volatile String reply =
      """
      {"score": 78, "matchedKeywords": ["Java", "Spring Boot"], "missingKeywords": ["Kafka"],
       "suggestions": ["Mention the Kafka consumer you built, if you did."]}
      """;
  public volatile String lastPrompt;

  /** When set, picks the reply from the prompt; for features that call the model per item. */
  public volatile java.util.function.Function<String, String> replyFor;

  /** Every prompt since the last reset, in order. */
  public final java.util.List<String> prompts =
      java.util.Collections.synchronizedList(new java.util.ArrayList<>());

  @Override
  public ChatResponse call(Prompt prompt) {
    calls.incrementAndGet();
    lastPrompt = prompt.getContents();
    prompts.add(lastPrompt);
    String text = replyFor != null ? replyFor.apply(lastPrompt) : reply;
    if (text == null) throw new IllegalStateException("model down");
    return new ChatResponse(List.of(new Generation(new AssistantMessage(text))));
  }
}
