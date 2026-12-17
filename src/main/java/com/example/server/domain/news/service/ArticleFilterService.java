package com.example.server.domain.news.service;

import com.example.server.domain.news.client.GeminiTextClient;
import com.example.server.domain.news.prompt.NewsPrompts;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleFilterService {

    private static final int MAX_INPUT_CHARS = 1500;

    private final GeminiTextClient geminiTextClient;

    public FilterResult filter(String title, String content) {
        String user = NewsPrompts.FILTER_USER.formatted(
                safeTrim(title, 200), safeTrim(content, MAX_INPUT_CHARS));

        String raw = geminiTextClient.generate(NewsPrompts.FILTER_SYSTEM, user, 0.0, 256);
        return parse(raw);
    }

    /**
     * Python 구현은 본문 전체에 "PASS"가 있으면 통과로 봐서 오탐이 가능합니다.
     * 여기서는 "결과:" 라인만 보고 판정합니다.
     */
    private FilterResult parse(String raw) {
        boolean passed = false;
        String reason = "문제없음";

        for (String line : raw.split("\\R")) {
            String t = line.trim();
            if (t.startsWith("결과:")) {
                passed = t.substring(3).trim().toUpperCase().startsWith("PASS");
            } else if (t.startsWith("이유:")) {
                reason = t.substring(3).trim();
            }
        }
        return new FilterResult(passed, reason);
    }

    private String safeTrim(String s, int max) {
        if (s == null) return "";
        String t = s.trim();
        return t.length() <= max ? t : t.substring(0, max);
    }

    public record FilterResult(boolean passed, String reason) {}
}