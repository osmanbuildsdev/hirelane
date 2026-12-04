package com.hirelane.support;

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

  @Override
  public ChatResponse call(Prompt prompt) {
    calls.incrementAndGet();
    lastPrompt = prompt.getContents();
    if (reply == null) throw new IllegalStateException("model down");
    return new ChatResponse(List.of(new Generation(new AssistantMessage(reply))));
  }
}
