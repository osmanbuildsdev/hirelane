package com.hireperch.ai;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class AiConfig {

  /** Runs model calls so they can be abandoned on timeout without holding a request thread. */
  @Bean(destroyMethod = "shutdownNow")
  ExecutorService aiExecutor() {
    return Executors.newVirtualThreadPerTaskExecutor();
  }
}
