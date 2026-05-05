package com.example.server.domain.content.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import com.example.server.domain.content.entity.Content;
import com.example.server.domain.content.entity.vo.ContentCategory;
import com.example.server.domain.content.entity.vo.ContentLevel;
import com.example.server.domain.content.repository.ContentRepository;
import com.example.server.domain.user.entity.vo.UserInterest;

import lombok.RequiredArgsConstructor;

/**
 * 홈 추천 글 선정. 홈 화면(미션 페이지)과 다음 글 계산이 같은 결과를 쓰도록 한 곳에 둔다.
 * 관심 카테고리 우선순위별로 안 읽은 최신 글을 고른다 (1개: 3 / 2개: 2+1 / 3개: 1+1+1)
 */
@Component
@RequiredArgsConstructor
public class HomeRecommendationFinder {

    private final ContentRepository contentRepository;

    /** interests는 우선순위 순서(1→2→3)로 정렬돼 있어야 한다 */
    public List<Content> find(Long userId, ContentLevel level, List<UserInterest> interests) {
        List<Content> result = new ArrayList<>();
        int totalCount = interests.size();

        if (totalCount == 1) {
            // 1순위 키워드에서 3개
            result.addAll(fetch(userId, level, interests.get(0), 3));
        } else if (totalCount == 2) {
            // 1순위 2개 / 2순위 1개
            result.addAll(fetch(userId, level, interests.get(0), 2));
            result.addAll(fetch(userId, level, interests.get(1), 1));
        } else if (totalCount >= 3) {
            result.addAll(fetch(userId, level, interests.get(0), 1));
            result.addAll(fetch(userId, level, interests.get(1), 1));
            result.addAll(fetch(userId, level, interests.get(2), 1));
        }
        return result;
    }

    private List<Content> fetch(Long userId, ContentLevel level, UserInterest interest, int size) {
        ContentCategory category = ContentCategory.valueOf(interest.getInterest().name());
        return contentRepository.findByCategoryAndLevelExcludeReadByUser(
                userId, level, category, PageRequest.of(0, size));
    }
}