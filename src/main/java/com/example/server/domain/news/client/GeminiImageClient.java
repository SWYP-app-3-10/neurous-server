package com.example.server.domain.news.client;

import com.example.server.domain.news.dto.GeminiImageProperties;
import com.example.server.domain.news.prompt.NeurousStyleReference;
import com.example.server.global.exception.model.GeminiNoImageException;
import com.example.server.global.exception.model.GeminiRateLimitException;
import com.example.server.global.logging.ExternalApiLog;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Base64;
import java.util.regex.Pattern;

@Slf4j
@Component
@RequiredArgsConstructor
public class GeminiImageClient {

    private static final Pattern API_KEY = Pattern.compile("AIza[0-9A-Za-z_\\-]{35}");

    private final GeminiImageProperties props;
    private final NeurousStyleReference styleReference;

    private final ObjectMapper om = new ObjectMapper();

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public byte[] generatePng(String prompt) {
        log.info("[gemini-image] model={} styleRef={}", props.model(), styleReference.isAvailable());
        try {
            return doCall(prompt);
        } catch (GeminiRateLimitException | GeminiNoImageException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException("Gemini image generation error", e);
        }
    }

    private byte[] doCall(String prompt) throws Exception {
        String url = props.baseUrl() + "/v1beta/models/" + props.model() + ":generateContent";
        URI uri = URI.create(url);

        HttpRequest req = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(Duration.ofMillis(props.timeoutMs()))
                .header("x-goog-api-key", props.apiKey())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(buildBody(prompt)))
                .build();

        long startNs = System.nanoTime();
        HttpResponse<String> res;
        try {
            res = http.send(req, HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {   // 타임아웃(HttpTimeoutException), 연결 실패
            ExternalApiLog.result("POST", uri, -1, elapsedMs(startNs), e);
            throw e;
        }
        int status = res.statusCode();
        String json = res.body();
        ExternalApiLog.result("POST", uri, status, elapsedMs(startNs), null);

        if (status == 429) throw new GeminiRateLimitException(mask(json));
        if (status < 200 || status >= 300) {
            throw new RuntimeException("Gemini failed status=" + status + ", body=" + mask(json));
        }

        JsonNode root = om.readTree(json);
        JsonNode parts = root.at("/candidates/0/content/parts");
        String finishReason = root.at("/candidates/0/finishReason").asText("");
        if (parts == null || !parts.isArray()) {
            log.warn("[gemini-image] 응답에 parts 없음 finishReason={}", finishReason);   // 안전 필터 차단 등
            throw new GeminiNoImageException(mask(json));
        }

        for (JsonNode part : parts) {
            JsonNode inlineData = part.get("inlineData");
            if (inlineData != null && inlineData.get("data") != null) {
                byte[] png = Base64.getDecoder().decode(inlineData.get("data").asText());
                log.atInfo().addKeyValue("api", "gemini-image").addKeyValue("model", props.model())
                        .addKeyValue("finishReason", finishReason).addKeyValue("bytes", png.length)
                        .log("[gemini-image] 생성 성공 model={} bytes={}", props.model(), png.length);
                return png;
            }
        }

        log.warn("[gemini-image] 이미지 파트 없음 finishReason={}", finishReason);
        throw new GeminiNoImageException(mask(json));
    }

    private static long elapsedMs(long startNs) {
        return (System.nanoTime() - startNs) / 1_000_000;
    }

    /**
     * 스타일 참조 이미지를 첫 번째 파트로, 프롬프트를 두 번째 파트로 보냅니다.
     * 참조 이미지를 먼저 두는 편이 스타일 추종이 안정적입니다.
     */
    private String buildBody(String prompt) {
        ObjectNode root = om.createObjectNode();

        ArrayNode parts = om.createArrayNode();

        if (styleReference.isAvailable()) {
            ObjectNode inline = om.createObjectNode();
            inline.put("mimeType", styleReference.mimeType());
            inline.put("data", styleReference.base64());
            parts.add(om.createObjectNode().set("inlineData", inline));
        }

        parts.add(om.createObjectNode().put("text", prompt));

        ObjectNode content = om.createObjectNode();
        content.put("role", "user");
        content.set("parts", parts);
        root.set("contents", om.createArrayNode().add(content));

        ObjectNode generationConfig = om.createObjectNode();
        generationConfig.set("responseModalities",
                om.createArrayNode().add("TEXT").add("IMAGE"));
        root.set("generationConfig", generationConfig);

        return root.toString();
    }

    /** Google은 에러 응답에 API 키를 echo 하므로 로그 전에 가립니다 */
    private static String mask(String body) {
        if (body == null) return "";
        return API_KEY.matcher(body).replaceAll("AIza***REDACTED***");
    }
}