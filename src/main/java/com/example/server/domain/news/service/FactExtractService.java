package com.example.server.domain.news.service;

import com.example.server.domain.content.entity.vo.ContentCategory;
import com.example.server.domain.news.client.GeminiTextClient;
import com.example.server.domain.news.prompt.NewsPrompts;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class FactExtractService {

    private static final int MAX_INPUT_CHARS = 4000;

    private final GeminiTextClient geminiTextClient;

    public String extract(ContentCategory category, String title, String content) {
        String user = NewsPrompts.FACT_EXTRACT_USER.formatted(
                NewsPrompts.categoryLabel(category),
                safeTrim(title, 200),
                safeTrim(content, MAX_INPUT_CHARS));

        String facts = geminiTextClient.generate(NewsPrompts.FACT_EXTRACT_SYSTEM, user, 0.2, 1024);

        if (facts.isBlank()) {
            throw new IllegalStateException("사실 추출 결과가 비었습니다. title=" + title);
        }
        return facts;
    }

    private String safeTrim(String s, int max) {
        if (s == null) return "";
        String t = s.trim();
        return t.length() <= max ? t : t.substring(0, max);
    }
}