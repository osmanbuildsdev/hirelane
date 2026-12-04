package com.hirelane.resume;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("hirelane.storage")
public record StorageProperties(String path) {}
