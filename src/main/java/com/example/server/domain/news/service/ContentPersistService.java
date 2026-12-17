package com.example.server.domain.news.service;

import com.example.server.domain.content.entity.Content;
import com.example.server.domain.content.entity.vo.ContentCategory;
import com.example.server.domain.content.entity.vo.ContentLevel;
import com.example.server.domain.content.repository.ContentRepository;
import com.example.server.domain.news.entity.NewsArticle;
import com.example.server.domain.quiz.service.QuizGenerationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class ContentPersistService {

    private static final int TITLE_MAX = 100;   // content.title 컬럼 length=100

    private final ContentRepository contentRepository;
    private final QuizGenerationService quizGenerationService;

    @Transactional
    public Content save(NewsArticle a, ContentCategory category, ContentLevel level,
                        String body, String imageUrl) {

        Content saved = contentRepository.save(Content.builder()
                .title(clip(a.getTitle(), TITLE_MAX))
                .content(body)
                .contentCategory(category)
                .contentLevel(level)
                .imageUrl(imageUrl)
                .newsArticleId(a.getNewsArticleId())
                .batchTime(LocalDateTime.now())
                .contentDate(a.getPublishedAt().toLocalDateTime())
                .build());

        try {
            quizGenerationService.generateQuizForContent(saved);
        } catch (Exception e) {
            log.error("[quiz] generation failed contentId={}", saved.getContentId(), e);
        }
        return saved;
    }

    private String clip(String s, int max) {
        if (s == null) return "";
        String t = s.trim();
        return t.length() <= max ? t : t.substring(0, max);
    }
}