package com.example.server.domain.news.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record GeminiGenerateContentRequest(
        List<Content> contents,
        SystemInstruction systemInstruction,
        GenerationConfig generationConfig
) {
    public record Part(String text) {}

    public record Content(String role, List<Part> parts) {}

    public record SystemInstruction(List<Part> parts) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record GenerationConfig(
            Double temperature,
            Integer maxOutputTokens,
            String responseMimeType,   // "application/json" 이면 JSON 강제
            JsonNode responseSchema,   // 구조화 출력 스키마 (Pydantic 대체)
            ThinkingConfig thinkingConfig
    ) {}

    public record ThinkingConfig(Integer thinkingBudget) {}

    public static GeminiGenerateContentRequest of(String system, String user, GenerationConfig config) {
        SystemInstruction si = (system == null || system.isBlank())
                ? null
                : new SystemInstruction(List.of(new Part(system)));

        return new GeminiGenerateContentRequest(
                List.of(new Content("user", List.of(new Part(user)))),
                si,
                config
        );
    }
}