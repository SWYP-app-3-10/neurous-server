package com.example.server.domain.news.prompt;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.Base64;

@Slf4j
@Component
public class NeurousStyleReference {

    private static final String RESOURCE_PATH = "prompt/neurous-character.png";
    private static final String MIME_TYPE = "image/png";

    private String base64;

    @PostConstruct
    void load() {
        try (InputStream in = new ClassPathResource(RESOURCE_PATH).getInputStream()) {
            byte[] bytes = in.readAllBytes();
            this.base64 = Base64.getEncoder().encodeToString(bytes);
            log.info("[style-ref] loaded {} ({} bytes, base64 {} chars)",
                    RESOURCE_PATH, bytes.length, base64.length());
        } catch (IOException e) {
            // 참조 이미지가 없어도 서버는 떠야 함 — 스타일 참조 없이 텍스트만으로 생성
            log.warn("[style-ref] not found: {}. 스타일 참조 없이 생성됩니다.", RESOURCE_PATH);
            this.base64 = null;
        }
    }

    public boolean isAvailable() {
        return base64 != null && !base64.isBlank();
    }

    public String base64() {
        return base64;
    }

    public String mimeType() {
        return MIME_TYPE;
    }
}