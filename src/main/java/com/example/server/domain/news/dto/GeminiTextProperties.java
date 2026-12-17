package com.example.server.domain.news.dto;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "google.gemini.text")
public record GeminiTextProperties(
        String apiKey,
        String baseUrl,
        String model,
        long timeoutMs,
        int maxRpm,
        int maxRetries,
        long baseBackoffMs,
        long maxBackoffMs
) {}