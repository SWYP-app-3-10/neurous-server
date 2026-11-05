package com.example.server.domain.news.controller;

import com.example.server.domain.news.service.ContentGenerationService;
import com.example.server.domain.news.service.NewsCrawlingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/admin/news")
@RequiredArgsConstructor
@Profile("local")   // 운영 배포 방지
public class NewsAdminController {

    private final NewsCrawlingService newsCrawlingService;
    private final ContentGenerationService contentGenerationService;

    /** 1단계: 네이버 뉴스 크롤링 → news_article 적재 */
    @PostMapping("/crawl")
    public ResponseEntity<Map<String, Object>> crawl() {
        int saved = newsCrawlingService.crawlAllCategories();
        log.info("[admin] crawled={}", saved);
        return ResponseEntity.ok(Map.of("crawled", saved));
    }

    /** 2단계: news_article → 레벨별 content + quiz + image 생성 */
    @PostMapping("/generate")
    public ResponseEntity<Map<String, Object>> generate() {
        int generated = contentGenerationService.generateAllCategories();
        log.info("[admin] generated={}", generated);
        return ResponseEntity.ok(Map.of("generated", generated));
    }

    /** 크롤링 + 생성 한 번에 (스케줄러 run()과 동일 흐름) */
    @PostMapping("/pipeline")
    public ResponseEntity<Map<String, Object>> pipeline() {
        OffsetDateTime from = OffsetDateTime.now();
        int crawled = newsCrawlingService.crawlAllCategories();
        OffsetDateTime to = OffsetDateTime.now();
        int generated = contentGenerationService.generateByCrawledWindow(from, to);
        return ResponseEntity.ok(Map.of("crawled", crawled, "generated", generated));
    }
}