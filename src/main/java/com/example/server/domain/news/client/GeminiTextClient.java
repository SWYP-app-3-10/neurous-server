package com.example.server.domain.news.client;

import com.example.server.domain.news.dto.GeminiGenerateContentRequest;
import com.example.server.domain.news.dto.GeminiGenerateContentRequest.GenerationConfig;
import com.example.server.domain.news.dto.GeminiGenerateContentRequest.ThinkingConfig;
import com.example.server.domain.news.dto.GeminiGenerateContentResponse;
import com.example.server.domain.news.dto.GeminiTextProperties;
import com.example.server.global.exception.model.GeminiRateLimitException;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
@Component
public class GeminiTextClient {

    private static final ThinkingConfig NO_THINKING = new ThinkingConfig(0);

    private final WebClient webClient;
    private final GeminiTextProperties props;
    private final AtomicLong nextAllowedAtMs = new AtomicLong(0);

    public GeminiTextClient(WebClient.Builder builder, GeminiTextProperties props) {
        this.props = props;
        this.webClient = builder.baseUrl(props.baseUrl()).build();
    }

    /** 일반 텍스트 생성 */
    public String generate(String system, String user, double temperature, int maxOutputTokens) {
        return execute(GeminiGenerateContentRequest.of(system, user,
                new GenerationConfig(temperature, maxOutputTokens, null, null, NO_THINKING)));
    }

    /** JSON 강제 생성 (Python의 with_structured_output 대체) */
    public String generateJson(String system, String user, double temperature,
                               int maxOutputTokens, JsonNode responseSchema) {
        return execute(GeminiGenerateContentRequest.of(system, user,
                new GenerationConfig(temperature, maxOutputTokens,
                        "application/json", responseSchema, NO_THINKING)));
    }

    private String execute(GeminiGenerateContentRequest req) {
        int maxTry = Math.max(props.maxRetries(), 0) + 1;
        RuntimeException last = null;

        for (int attempt = 1; attempt <= maxTry; attempt++) {
            try {
                throttleByMinInterval();
                return call(req);
            } catch (GeminiRateLimitException e) {
                last = e;
                if (attempt == maxTry) {
                    log.atWarn().addKeyValue("api", "gemini").addKeyValue("attempt", attempt)
                            .log("[gemini-text] 429 재시도 소진 ({}회)", maxTry);
                    break;
                }
                long backoffMs = computeBackoffMs(attempt);
                log.atWarn().addKeyValue("api", "gemini").addKeyValue("attempt", attempt)
                        .addKeyValue("backoffMs", backoffMs)
                        .log("[gemini-text] 429 rate limit, {}ms 후 재시도 ({}/{})", backoffMs, attempt, maxTry);
                sleepQuietly(backoffMs);
            }
        }
        throw last != null ? last : new IllegalStateException("[GEMINI] unknown failure");
    }

    private String call(GeminiGenerateContentRequest req) {
        GeminiGenerateContentResponse res = webClient.post()
                .uri(b -> b.path("/v1beta/models/{model}:generateContent").build(props.model()))
                .header("x-goog-api-key", props.apiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .bodyValue(req)
                .retrieve()
                .onStatus(status -> status.value() == 429,
                        resp -> resp.bodyToMono(String.class).defaultIfEmpty("")
                                .flatMap(body -> Mono.error(new GeminiRateLimitException(body))))
                .onStatus(HttpStatusCode::isError,
                        resp -> resp.bodyToMono(String.class).defaultIfEmpty("")
                                .flatMap(body -> Mono.error(new RuntimeException(
                                        "[GEMINI] HTTP " + resp.statusCode().value() + " body=" + body))))
                .bodyToMono(GeminiGenerateContentResponse.class)
                .timeout(Duration.ofMillis(props.timeoutMs()))
                .block();

        if (res == null) return "";

        String text = res.textOrEmpty().trim();
        String finish = res.finishReasonOrEmpty();

        Integer outTokens = res.usageMetadata() == null ? null : res.usageMetadata().candidatesTokenCount();
        log.atInfo().addKeyValue("api", "gemini").addKeyValue("model", props.model())
                .addKeyValue("finishReason", finish).addKeyValue("outTokens", outTokens)
                .log("[gemini-text] model={} finish={} outTokens={} len={}",
                        props.model(), finish, outTokens, text.length());

        if (text.isBlank()) {
            throw new IllegalStateException("[GEMINI] 빈 응답. finishReason=" + finish);
        }
        if ("MAX_TOKENS".equals(finish)) {
            log.warn("[gemini-text] 출력이 토큰 한도에서 잘렸습니다. maxOutputTokens 상향 필요");
        }
        return text;
    }

    private void throttleByMinInterval() {
        int rpm = Math.max(props.maxRpm(), 1);
        long minIntervalMs = Math.max(60_000L / rpm, 100L);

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

    private long computeBackoffMs(int attempt) {
        long base = Math.max(props.baseBackoffMs(), 200);
        long max = Math.max(props.maxBackoffMs(), base);
        long exp = Math.min(base * (1L << Math.min(attempt - 1, 10)), max);
        long jitter = ThreadLocalRandom.current().nextLong(0, Math.max(250, exp / 4));
        return Math.min(exp + jitter, max);
    }

    private void sleepQuietly(long ms) {
        if (ms <= 0) return;
        try { Thread.sleep(ms); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
    }
}