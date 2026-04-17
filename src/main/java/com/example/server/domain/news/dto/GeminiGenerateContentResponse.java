package com.example.server.domain.news.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GeminiGenerateContentResponse(
        List<Candidate> candidates,
        UsageMetadata usageMetadata
) {
    public String textOrEmpty() {
        if (candidates == null || candidates.isEmpty()) return "";
        Candidate c = candidates.get(0);
        if (c == null || c.content() == null || c.content().parts() == null) return "";

        StringBuilder sb = new StringBuilder();
        for (Part p : c.content().parts()) {
            if (p != null && p.text() != null) sb.append(p.text());
        }
        return sb.toString();
    }

    public String finishReasonOrEmpty() {
        if (candidates == null || candidates.isEmpty() || candidates.get(0) == null) return "";
        String fr = candidates.get(0).finishReason();
        return fr == null ? "" : fr;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Candidate(Content content, String finishReason) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Content(String role, List<Part> parts) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Part(String text) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record UsageMetadata(
            Integer promptTokenCount,
            Integer candidatesTokenCount,
            Integer totalTokenCount
    ) {}
}