package com.example.server.domain.content.service;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import com.example.server.domain.content.entity.Content;
import com.example.server.domain.content.entity.vo.ContentCategory;
import com.example.server.domain.content.entity.vo.ContentLevel;
import com.example.server.domain.content.repository.ContentRepository;
import com.example.server.domain.content.repository.ReadContentRepository;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.entity.vo.UserInterest;
import com.example.server.domain.user.repository.UserRepository;

import lombok.RequiredArgsConstructor;

/**
 * 다음 글 선정
 * 1. 관심 카테고리 순서 규칙으로 다음 카테고리를 정한다
 * 2. 그 카테고리에서 난이도가 맞고, 안 읽었고, 홈 추천에 남아 있지 않은 최신 글을 고른다
 * 3. 없으면 null (다음 글 없음)
 */
@Service
@RequiredArgsConstructor
public class NextContentService {

    private static final PageRequest FIRST_ONE = PageRequest.of(0, 1);
    private static final List<Long> NO_EXCLUDE = List.of(-1L); // NOT IN () 문법 오류 방지

    private final UserRepository userRepository;
    private final ContentRepository contentRepository;
    private final ReadContentRepository readContentRepository;
    private final HomeRecommendationFinder homeRecommendationFinder;

    /** 현재 글의 읽기 기록이 저장된 뒤에 호출해야 한다 (현재 글이 후보와 홈 추천에서 빠지도록) */
    public Long findNextContentId(User user, Content current) {
        List<UserInterest> interests = userRepository.findInterestsOrderByPriority(user.getId());
        if (interests.isEmpty()) {
            return null;
        }

        List<ContentCategory> categories = interests.stream()
                .map(interest -> ContentCategory.valueOf(interest.getInterest().name()))
                .toList();

        ContentCategory nextCategory = decideNextCategory(
                categories,
                current.getContentCategory(),
                findPreviousCategoryIfNeeded(user.getId(), current, categories));

        ContentLevel level = ContentLevel.from(user.getLevel().name());

        List<Long> homeContentIds = homeRecommendationFinder.find(user.getId(), level, interests).stream()
                .map(Content::getContentId)
                .toList();

        return contentRepository.findNextContentCandidates(
                        user.getId(),
                        level,
                        nextCategory,
                        homeContentIds.isEmpty() ? NO_EXCLUDE : homeContentIds,
                        FIRST_ONE)
                .stream()
                .findFirst()
                .map(Content::getContentId)
                .orElse(null);
    }

    /**
     * 다음 카테고리 결정 (categories는 우선순위 순서)
     * - 현재 글이 관심 카테고리가 아니면 1순위
     * - 1개: 항상 1순위
     * - 2개: 1 → 2 → 1 반복. 현재가 1순위면 직전 글을 보고 판단
     *        (직전이 2순위였으면 패턴의 3번째 자리 → 다시 1순위, 아니면 2순위)
     * - 3개: 1 → 2 → 3 반복
     */
    static ContentCategory decideNextCategory(
            List<ContentCategory> categories, ContentCategory current, ContentCategory previous) {

        int index = categories.indexOf(current);
        if (index < 0) {
            return categories.get(0);
        }

        ContentCategory first = categories.get(0);

        return switch (categories.size()) {
            case 1 -> first;
            case 2 -> {
                ContentCategory second = categories.get(1);
                if (current == second) {
                    yield first;
                }
                yield previous == second ? first : second;
            }
            default -> categories.get((index + 1) % categories.size());
        };
    }

    /** 관심 카테고리가 2개이고 현재 글이 1순위일 때만 직전 글 카테고리가 필요하다 */
    private ContentCategory findPreviousCategoryIfNeeded(
            Long userId, Content current, List<ContentCategory> categories) {

        if (categories.size() != 2 || current.getContentCategory() != categories.get(0)) {
            return null;
        }
        return readContentRepository.findRecentReadCategories(userId, current.getContentId(), FIRST_ONE)
                .stream()
                .findFirst()
                .orElse(null);
    }
}