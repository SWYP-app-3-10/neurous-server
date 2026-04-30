package com.example.server.domain.news.service;

import com.example.server.domain.news.client.GeminiImageClient;
import com.example.server.domain.news.client.ObjectStorageClient;
import com.example.server.domain.news.dto.GeminiImageProperties;
import com.example.server.domain.news.entity.NewsArticle;
import com.example.server.domain.news.prompt.ImagePrompts;
import com.example.server.domain.news.repository.NewsArticleRepository;
import com.example.server.global.exception.model.GeminiNoImageException;
import com.example.server.global.exception.model.GeminiRateLimitException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
@Service
@RequiredArgsConstructor
@Profile("!test")
public class ArticleImageGenerationService {

    private final GeminiImageClient gemini;
    private final GeminiImageProperties geminiProps;

    private final ObjectStorageClient objectStorage;
    private final NewsArticleRepository newsArticleRepository;

    private final Semaphore singleFlight = new Semaphore(1);
    private final AtomicLong nextAllowedAtMs = new AtomicLong(0);

    /** 스타일 지시가 희석되지 않도록 기사 컨텍스트는 짧게 */
    private static final int MAX_CONTEXT_CHARS = 800;

    @Transactional
    public String ensureImageUrl(NewsArticle a) {

        if (a.getImageUrl() != null && !a.getImageUrl().isBlank()) {
            return a.getImageUrl();
        }

        String prompt = buildImagePrompt(a);

        try {
            singleFlight.acquire();
            throttleByMinInterval();

            byte[] png = callWithRetry(a.getNewsArticleId(), prompt);
            if (png == null) return null;

            String key = objectStorage.buildKey("news_" + a.getNewsArticleId() + ".png");
            String url = objectStorage.uploadPng(key, png);

            a.setImageUrl(url);
            newsArticleRepository.save(a);

            return url;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("interrupted while generating image", e);
        } finally {
            singleFlight.release();
        }
    }

    private void throttleByMinInterval() {
        int rpm = Math.max(geminiProps.maxRpm(), 1);
        long minIntervalMs = Math.max(60_000L / rpm, 200L);

        while (true) {
            long now = System.currentTimeMillis();
            long allowedAt = nextAllowedAtMs.get();
            long wait = allowedAt - now;

            if (wait <= 0) {
                if (nextAllowedAtMs.compareAndSet(allowedAt, now + minIntervalMs)) return;
                continue;
            }
            sleepQuietly(wait);
        }
    }

    private byte[] callWithRetry(Long newsArticleId, String prompt) {
        RuntimeException last = null;

        int maxTry = Math.max(geminiProps.maxRetries(), 0) + 1;

        for (int attempt = 1; attempt <= maxTry; attempt++) {
            try {
                return gemini.generatePng(prompt);

            } catch (GeminiRateLimitException e) {
                last = e;
                if (attempt == maxTry) break;

                long backoff = computeBackoffMs(attempt);
                log.atWarn().addKeyValue("api", "gemini-image").addKeyValue("attempt", attempt)
                        .addKeyValue("backoffMs", backoff)
                        .log("[gemini-image] 429 rate limit, {}ms 후 재시도 ({}/{})", backoff, attempt, maxTry);
                sleepQuietly(backoff);

            } catch (GeminiNoImageException e) {
                log.warn("[gemini-image] 이미지 없이 응답, 썸네일 생략");   // 지금은 아무 로그 없이 null 반환
                return null;
            }
        }
        log.atWarn().addKeyValue("api", "gemini-image").addKeyValue("attempt", maxTry)
                .addKeyValue("outcome", "exhausted")
                .log("[gemini-image] 429 재시도 소진 ({}회), 썸네일 생략", maxTry);
        return null;
    }

    private long computeBackoffMs(int attempt) {
        long base = Math.max(geminiProps.baseBackoffMs(), 200);
        long max = Math.max(geminiProps.maxBackoffMs(), base);

        long exp = base * (1L << Math.min(attempt - 1, 10));
        long capped = Math.min(exp, max);

        long jitter = ThreadLocalRandom.current().nextLong(0, Math.max(250, capped / 4));
        return Math.min(capped + jitter, max);
    }

    private void sleepQuietly(long ms) {
        if (ms <= 0) return;
        try { Thread.sleep(ms); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
    }

    private String buildImagePrompt(NewsArticle a) {
        String title = firstNonBlank(a.getTitle(), "");
        String context = firstNonBlank(a.getContentClean(), a.getDescription(), title);

        return ImagePrompts.NEUROUS_THUMBNAIL.formatted(
                safeTrim(title, 200),
                safeTrim(context, MAX_CONTEXT_CHARS));
    }

    private String firstNonBlank(String... xs) {
        for (String x : xs) {
            if (x != null && !x.isBlank()) return x;
        }
        return "";
    }

    private String safeTrim(String s, int max) {
        if (s == null) return "";
        String t = s.trim();
        return t.length() <= max ? t : t.substring(0, max);
    }
}
