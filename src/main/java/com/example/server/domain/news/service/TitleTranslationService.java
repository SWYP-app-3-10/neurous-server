package com.example.server.domain.news.service;

import com.example.server.domain.news.client.GeminiTextClient;
import com.example.server.domain.news.prompt.NewsPrompts;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class TitleTranslationService {

    private final GeminiTextClient geminiTextClient;

    @Value("${title.translation.max-retries:2}")
    private int maxRetries;

    public String translateKoTitleToEn(String titleKo) {
        String ko = clip(safeOneLine(titleKo), 120);
        if (ko.isBlank()) return "";

        for (int i = 0; i < maxRetries; i++) {
            try {
                String raw = geminiTextClient.generate(
                        NewsPrompts.TITLE_TRANSLATE_SYSTEM,
                        "Korean headline: " + ko,
                        0.2,
                        256);

                String en = normalizeTranslation(raw);
                if (!en.isBlank()) return clip(en, 140);
            } catch (Exception e) {
                log.warn("[title] translation failed attempt={}", i + 1, e);
            }
        }
        return "";
    }

    private String normalizeTranslation(String s) {
        if (s == null) return "";
        String t = s.replaceAll("\\s+", " ").trim();

        t = t.replaceFirst("^(English|EN|Translation)\\s*:\\s*", "").trim();

        if ((t.startsWith("\"") && t.endsWith("\"")) || (t.startsWith("“") && t.endsWith("”"))) {
            t = t.substring(1, t.length() - 1).trim();
        }
        return t;
    }

    private String safeOneLine(String s) {
        if (s == null) return "";
        return s.replaceAll("\\s+", " ").trim();
    }

    private String clip(String s, int maxLen) {
        if (s == null) return "";
        return (s.length() <= maxLen) ? s : s.substring(0, maxLen);
    }
}