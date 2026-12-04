package com.hirelane.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("hirelane.cors")
public record CorsProperties(List<String> allowedOrigins) {}
