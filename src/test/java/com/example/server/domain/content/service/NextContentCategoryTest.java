package com.example.server.domain.content.service;

import static com.example.server.domain.content.entity.vo.ContentCategory.*;
import static org.assertj.core.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.example.server.domain.content.entity.vo.ContentCategory;

class NextContentCategoryTest {

    private ContentCategory next(List<ContentCategory> interests, ContentCategory current, ContentCategory previous) {
        return NextContentService.decideNextCategory(interests, current, previous);
    }

    @Test
    @DisplayName("관심 카테고리가 1개면 항상 1순위")
    void oneInterest() {
        assertThat(next(List.of(ECONOMY), ECONOMY, null)).isEqualTo(ECONOMY);
    }

    @Test
    @DisplayName("관심 카테고리가 2개면 1 → 2 → 1 순서를 반복한다")
    void twoInterests() {
        List<ContentCategory> interests = List.of(ECONOMY, IT_SCIENCE);

        // 경제(직전 없음) → 과학
        assertThat(next(interests, ECONOMY, null)).isEqualTo(IT_SCIENCE);
        // 과학 → 경제
        assertThat(next(interests, IT_SCIENCE, ECONOMY)).isEqualTo(ECONOMY);
        // 경제(직전 과학, 패턴의 3번째) → 경제 (다음 주기 시작)
        assertThat(next(interests, ECONOMY, IT_SCIENCE)).isEqualTo(ECONOMY);
        // 경제(직전 경제, 다음 주기 1번째) → 과학
        assertThat(next(interests, ECONOMY, ECONOMY)).isEqualTo(IT_SCIENCE);
    }

    @Test
    @DisplayName("관심 카테고리가 3개면 1 → 2 → 3 순서를 반복한다")
    void threeInterests() {
        List<ContentCategory> interests = List.of(ECONOMY, IT_SCIENCE, LIFE_CULTURE);

        assertThat(next(interests, ECONOMY, null)).isEqualTo(IT_SCIENCE);
        assertThat(next(interests, IT_SCIENCE, null)).isEqualTo(LIFE_CULTURE);
        assertThat(next(interests, LIFE_CULTURE, null)).isEqualTo(ECONOMY);
    }

    @Test
    @DisplayName("현재 글이 관심 카테고리가 아니면 1순위부터 시작한다")
    void notInterested_startsFromFirst() {
        assertThat(next(List.of(ECONOMY, IT_SCIENCE), POLITICS, null)).isEqualTo(ECONOMY);
        assertThat(next(List.of(ECONOMY, IT_SCIENCE, LIFE_CULTURE), WORLD, null)).isEqualTo(ECONOMY);
    }
}