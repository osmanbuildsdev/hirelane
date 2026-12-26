package com.hireperch.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param allowedOrigins exact web origins, e.g. a web app served from another host
 * @param allowedOriginPatterns wildcard origins; by default the browser extension
 *     (chrome-extension://*). Safe because the API uses bearer tokens, never cookies, so an allowed
 *     origin gains nothing without the user's token.
 */
@ConfigurationProperties("hireperch.cors")
public record CorsProperties(List<String> allowedOrigins, List<String> allowedOriginPatterns) {}
