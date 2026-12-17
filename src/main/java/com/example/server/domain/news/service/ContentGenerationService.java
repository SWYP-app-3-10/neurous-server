package com.example.server.domain.news.service;

import com.example.server.domain.content.entity.Content;
import com.example.server.domain.content.entity.vo.ContentCategory;
import com.example.server.domain.content.entity.vo.ContentLevel;
import com.example.server.domain.content.repository.ContentRepository;
import com.example.server.domain.news.client.GeminiTextClient;
import com.example.server.domain.news.entity.NewsArticle;
import com.example.server.domain.news.entity.vo.NewsCategory;
import com.example.server.domain.news.prompt.LevelConstraint;
import com.example.server.domain.news.prompt.NewsPrompts;
import com.example.server.domain.news.repository.NewsArticleRepository;
import com.example.server.domain.news.support.TextSimilarity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;

@Slf4j
@RequiredArgsConstructor
@Service
@Profile("!test")
public class ContentGenerationService {

    private static final int MAX_SOURCE_CHARS = 4000;

    private final NewsArticleRepository newsArticleRepository;
    private final ContentRepository contentRepository;

    private final GeminiTextClient geminiTextClient;
    private final ArticleFilterService articleFilterService;
    private final FactExtractService factExtractService;
    private final ArticleImageGenerationService articleImageGenerationService;
    private final ContentPersistService contentPersistService;

    @Value("${content.generation.per-category-size:10}")
    private int perCategorySize;

    /** 유사도 임계값 — 이 값 이상이면 재생성 (pipeline.py SIMILARITY_THRESHOLD) */
    @Value("${content.generation.similarity-threshold:0.5}")
    private double similarityThreshold;

    /** 최대 재생성 횟수 (pipeline.py MAX_REGEN) */
    @Value("${content.generation.max-regen:2}")
    private int maxRegen;

    public int generateAllCategories() {
        int saved = 0;
        for (NewsCategory category : NewsCategory.values()) {
            List<NewsArticle> articles = newsArticleRepository
                    .findByCategoryOrderByPublishedAtDesc(category, PageRequest.of(0, perCategorySize))
                    .getContent();
            saved += generateForArticles(articles);
        }
        return saved;
    }

    public int generateByCrawledWindow(OffsetDateTime from, OffsetDateTime to) {
        int saved = 0;
        for (NewsCategory category : NewsCategory.values()) {
            saved += generateForArticles(
                    newsArticleRepository.findByCategoryAndCrawledAtBetweenOrderByCrawledAtAsc(category, from, to));
        }
        return saved;
    }

    private int generateForArticles(List<NewsArticle> articles) {
        int saved = 0;
        for (NewsArticle a : articles) {
            try {
                saved += generatePipeline(a);
            } catch (Exception e) {
                log.error("[content] pipeline failed articleId={}", a.getNewsArticleId(), e);
            }
        }
        return saved;
    }

    /**
     * neurous_content 파이프라인 이식.
     * ① 필터 → (②는 크롤러 결과로 대체) → ③ 사실 추출 → ④ 레벨별 생성 → ⑤ 유사도 검증/재생성
     */
    private int generatePipeline(NewsArticle a) {

        // 이미 3레벨 모두 있으면 스킵 (LLM 호출 전에 차단)
        List<ContentLevel> targets = List.of(
                ContentLevel.BEGINNER, ContentLevel.INTERMEDIATE, ContentLevel.ADVANCED);

        List<ContentLevel> missing = targets.stream()
                .filter(l -> !contentRepository.existsByNewsArticleIdAndContentLevel(a.getNewsArticleId(), l))
                .toList();

        if (missing.isEmpty()) return 0;

        String source = firstNonBlank(a.getContentClean(), a.getDescription());
        if (source.isBlank()) {
            log.warn("[content] 원문 비어있음 articleId={}", a.getNewsArticleId());
            return 0;
        }

        // ── Step 1: 필터 ────────────────────────────────────────────
        ArticleFilterService.FilterResult filtered = articleFilterService.filter(a.getTitle(), source);
        if (!filtered.passed()) {
            log.info("[content] 필터 거부 articleId={} reason={}", a.getNewsArticleId(), filtered.reason());
            return 0;
        }

        ContentCategory category = ContentCategory.valueOf(a.getCategory().name());

        // ── Step 3: 사실 추출 (기사당 1회 — 3레벨이 공유) ──────────
        String facts = factExtractService.extract(category, a.getTitle(), source);

        // 이미지 1회 생성 (레벨 공통)
        String imageUrl = safeImageUrl(a);

        int saved = 0;
        for (ContentLevel level : missing) {
            // ── Step 4 + 5 ─────────────────────────────────────────
            GeneratedContent generated = generateWithSimilarityGuard(category, facts, source, level);

            Content entity = contentPersistService.save(a, category, level, generated.body(), imageUrl);
            saved++;

            log.info("[content] saved contentId={} level={} similarity={} regen={}",
                    entity.getContentId(), level, generated.similarity(), generated.regenCount());
        }
        return saved;
    }

    /** Step 4 생성 + Step 5 코사인 유사도 검증 → 초과 시 재생성 */
    private GeneratedContent generateWithSimilarityGuard(ContentCategory category,
                                                         String facts,
                                                         String original,
                                                         ContentLevel level) {
        LevelConstraint constraint = LevelConstraint.of(level);

        String body = "";
        double similarity = 0.0;
        int regenCount = 0;

        for (int attempt = 0; attempt <= maxRegen; attempt++) {
            boolean regen = attempt > 0;
            body = callGemini(category, facts, constraint, regen);
            similarity = TextSimilarity.cosine(original, body);

            log.debug("[content] level={} attempt={} similarity={} constraintOk={}",
                    level, attempt, similarity, constraint.matches(body));

            if (similarity < similarityThreshold) break;

            regenCount++;
            if (attempt == maxRegen) {
                log.warn("[content] 유사도 임계 초과 상태로 확정 level={} similarity={}", level, similarity);
            }
        }
        return new GeneratedContent(body, Math.round(similarity * 10_000) / 10_000.0, regenCount);
    }

    private String callGemini(ContentCategory category, String facts,
                              LevelConstraint constraint, boolean regen) {
        String factsInput = regen
                ? NewsPrompts.CONTENT_REGEN_HINT + "\n\n" + facts
                : facts;

        String user = NewsPrompts.CONTENT_GEN_USER.formatted(
                constraint.description(),
                NewsPrompts.categoryLabel(category),
                factsInput);

        String raw = geminiTextClient.generate(
                NewsPrompts.CONTENT_GEN_SYSTEM, user, 0.8, constraint.maxOutputTokens());

        return sanitize(raw);
    }

    /** 모델이 "제목:" / "본문:" 라벨이나 코드펜스를 붙이는 경우 제거 */
    private String sanitize(String raw) {
        if (raw == null) return "";
        String t = raw.trim();

        if (t.startsWith("```")) {
            int nl = t.indexOf('\n');
            if (nl > 0) t = t.substring(nl + 1);
            int fence = t.lastIndexOf("```");
            if (fence >= 0) t = t.substring(0, fence);
        }

        t = t.replaceAll("(?m)^\\s*(제목|본문)\\s*:\\s*", "");
        t = t.replace("&quot;", "").replace("\"", "");
        return t.trim();
    }

    private String safeImageUrl(NewsArticle a) {
        try {
            return articleImageGenerationService.ensureImageUrl(a);
        } catch (Exception e) {
            log.error("[image] generation failed articleId={}", a.getNewsArticleId(), e);
            return a.getImageUrl();
        }
    }

    private String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v;
        }
        return "";
    }

    private record GeneratedContent(String body, double similarity, int regenCount) {}
}