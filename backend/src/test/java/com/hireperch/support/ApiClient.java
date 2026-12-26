package com.hireperch.support;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/** Thin HTTP helper for integration tests: never throws on 4xx/5xx, returns status + JSON. */
public final class ApiClient {

  public record Res<T>(int status, T body) {}

  private static final ParameterizedTypeReference<Map<String, Object>> MAP =
      new ParameterizedTypeReference<>() {};
  private static final ParameterizedTypeReference<List<Map<String, Object>>> LIST =
      new ParameterizedTypeReference<>() {};

  private final RestClient http;
  private final String token;

  private ApiClient(RestClient http, String token) {
    this.http = http;
    this.token = token;
  }

  public static ApiClient anonymous(int port) {
    return new ApiClient(
        RestClient.builder()
            .baseUrl("http://localhost:" + port + "/api/v1")
            .defaultStatusHandler(HttpStatusCode::isError, (req, res) -> {})
            .build(),
        null);
  }

  public static ApiClient withToken(int port, String token) {
    return new ApiClient(anonymous(port).http, token);
  }

  /** Registers a fresh user and returns a client authenticated as them. */
  public static ApiClient newUser(int port) {
    ApiClient anon = anonymous(port);
    var res =
        anon.post(
            "/auth/register",
            Map.of(
                "email", "u-" + UUID.randomUUID() + "@example.com", "password", "correct-horse"));
    if (res.status() != 201) throw new IllegalStateException("register failed: " + res);
    return new ApiClient(anon.http, (String) res.body().get("accessToken"));
  }

  public Res<Map<String, Object>> get(String path) {
    return exchange(http.get().uri(path), MAP);
  }

  public Res<List<Map<String, Object>>> getList(String path) {
    return exchange(http.get().uri(path), LIST);
  }

  public Res<Map<String, Object>> post(String path, Object body) {
    return exchange(http.post().uri(path).contentType(MediaType.APPLICATION_JSON).body(body), MAP);
  }

  public Res<Map<String, Object>> put(String path, Object body) {
    return exchange(http.put().uri(path).contentType(MediaType.APPLICATION_JSON).body(body), MAP);
  }

  public Res<Map<String, Object>> patch(String path, Object body) {
    return exchange(http.patch().uri(path).contentType(MediaType.APPLICATION_JSON).body(body), MAP);
  }

  public Res<Map<String, Object>> upload(String path, byte[] bytes, String filename) {
    var parts = new org.springframework.util.LinkedMultiValueMap<String, Object>();
    parts.add(
        "file",
        new org.springframework.core.io.ByteArrayResource(bytes) {
          @Override
          public String getFilename() {
            return filename;
          }
        });
    return exchange(
        http.post().uri(path).contentType(MediaType.MULTIPART_FORM_DATA).body(parts), MAP);
  }

  public Res<byte[]> getBytes(String path) {
    return exchange(http.get().uri(path), new ParameterizedTypeReference<byte[]>() {});
  }

  public Res<Map<String, Object>> delete(String path) {
    return exchange(http.delete().uri(path), MAP);
  }

  /** Error responses are Problem Details objects, so a list body is only read on success. */
  private <T> Res<T> exchange(
      RestClient.RequestHeadersSpec<?> spec, ParameterizedTypeReference<T> type) {
    if (token != null) spec = spec.header("Authorization", "Bearer " + token);
    return spec.exchange((req, res) -> {
      int status = res.getStatusCode().value();
      boolean readable = status != 204 && (status < 400 || type == MAP);
      return new Res<>(status, readable ? res.bodyTo(type) : null);
    });
  }
}
