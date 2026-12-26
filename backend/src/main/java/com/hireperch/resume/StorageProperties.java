package com.hireperch.resume;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("hireperch.storage")
public record StorageProperties(String path) {}
