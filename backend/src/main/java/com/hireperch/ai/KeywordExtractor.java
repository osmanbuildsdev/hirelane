package com.hireperch.ai;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Deterministic skill detection with a small dictionary. Runs before the LLM so the model gets
 * hints, and acts as a fallback when the model returns empty lists. Contributions welcome.
 */
@Component
public class KeywordExtractor {

  /** Canonical name -> regex (case-insensitive, matched on word-ish boundaries). */
  private static final Map<String, Pattern> TERMS = new LinkedHashMap<>();

  private static void term(String canonical, String regex) {
    TERMS.put(
        canonical,
        Pattern.compile(
            "(?<![\\p{L}\\p{N}+#.])(?:" + regex + ")(?![\\p{L}\\p{N}+#])",
            Pattern.CASE_INSENSITIVE));
  }

  static {
    // Languages
    term("Java", "java(?!\\s*script)");
    term("Kotlin", "kotlin");
    term("Python", "python");
    term("Go", "golang|go(?=\\s+(?:developer|engineer|language))");
    term("TypeScript", "typescript|ts(?=\\s+developer)");
    term("JavaScript", "javascript|js(?=\\s+developer)|ecmascript");
    term("C#", "c#|c\\s+sharp");
    term("C++", "c\\+\\+|cpp");
    term("Rust", "rust");
    term("PHP", "php");
    term("Ruby", "ruby");
    term("Swift", "swift");
    term("Dart", "dart");
    term("SQL", "sql");
    // Backend
    term("Spring Boot", "spring\\s*boot");
    term("Spring", "spring(?!\\s*boot)(?:\\s+framework)?");
    term("Hibernate", "hibernate");
    term("JPA", "jpa");
    term(".NET", "\\.net(?:\\s+core)?|dotnet|asp\\.net");
    term("Node.js", "node\\.?js|node");
    term("Express", "express(?:\\.js)?");
    term("NestJS", "nest\\.?js");
    term("Django", "django");
    term("FastAPI", "fastapi");
    term("Flask", "flask");
    term("Laravel", "laravel");
    term("REST", "rest(?:ful)?(?:\\s+api)?");
    term("GraphQL", "graphql");
    term("gRPC", "grpc");
    term("Microservices", "micro-?services?");
    // Frontend & mobile
    term("React", "react(?:\\.js|js)?(?!\\s+native)");
    term("React Native", "react\\s+native");
    term("Next.js", "next\\.?js");
    term("Vue", "vue(?:\\.js|js)?");
    term("Angular", "angular");
    term("Tailwind CSS", "tailwind(?:\\s*css)?");
    term("HTML", "html5?");
    term("CSS", "css3?");
    term("Flutter", "flutter");
    term("Android", "android");
    term("iOS", "ios");
    // Data
    term("PostgreSQL", "postgre(?:s|sql)");
    term("MySQL", "mysql");
    term("MongoDB", "mongo(?:db)?");
    term("Redis", "redis");
    term("Elasticsearch", "elastic\\s*search");
    term("Kafka", "kafka");
    term("RabbitMQ", "rabbit\\s*mq");
    term("Oracle", "oracle");
    term("MSSQL", "ms\\s*sql|sql\\s+server");
    term("Spark", "spark");
    term("Pandas", "pandas");
    term("TensorFlow", "tensorflow");
    term("PyTorch", "pytorch");
    // Infra & practice
    term("Docker", "docker");
    term("Kubernetes", "kubernetes|k8s");
    term("AWS", "aws|amazon\\s+web\\s+services");
    term("GCP", "gcp|google\\s+cloud");
    term("Azure", "azure");
    term("Terraform", "terraform");
    term("Linux", "linux");
    term("Git", "git(?!hub|lab)");
    term("CI/CD", "ci\\s*/\\s*cd|continuous\\s+integration");
    term("GitHub Actions", "github\\s+actions");
    term("Jenkins", "jenkins");
    term("JUnit", "junit");
    term("Testcontainers", "testcontainers");
    term("TDD", "tdd|test[-\\s]driven");
    term("Agile", "agile|çevik");
    term("Scrum", "scrum");
  }

  public Set<String> extract(String text) {
    Set<String> found = new LinkedHashSet<>();
    if (text == null || text.isBlank()) return found;
    TERMS.forEach((name, pattern) -> {
      if (pattern.matcher(text).find()) found.add(name);
    });
    return found;
  }
}
