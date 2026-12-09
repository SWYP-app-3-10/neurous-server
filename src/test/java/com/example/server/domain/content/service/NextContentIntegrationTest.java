package com.example.server.domain.content.service;

import static org.assertj.core.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.example.server.domain.attendance.repository.AttendanceRepository;
import com.example.server.domain.auth.enums.OAuthProvider;
import com.example.server.domain.content.dto.response.ContentDetailResponse;
import com.example.server.domain.content.entity.Content;
import com.example.server.domain.content.entity.vo.ContentCategory;
import com.example.server.domain.content.entity.vo.ContentLevel;
import com.example.server.domain.content.repository.ContentRepository;
import com.example.server.domain.content.repository.ReadContentRepository;
import com.example.server.domain.mission.repository.MissionRepository;
import com.example.server.domain.reward.repository.RewardHistoryRepository;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.entity.vo.UserField;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.support.IntegrationTestSupport;
import org.springframework.jdbc.core.JdbcTemplate;

class NextContentIntegrationTest extends IntegrationTestSupport {

    @Autowired private ContentService contentService;
    @Autowired private UserRepository userRepository;
    @Autowired private ContentRepository contentRepository;
    @Autowired private ReadContentRepository readContentRepository;
    @Autowired private RewardHistoryRepository rewardHistoryRepository;
    @Autowired private AttendanceRepository attendanceRepository;
    @Autowired private MissionRepository missionRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    private Long userId;
    private LocalDateTime baseTime;

    @BeforeEach
    void setUp() {
        User user = User.builder()
                .name("tester")
                .provider(OAuthProvider.KAKAO)
                .providerId("test-provider-id")
                .build();
        user.updateInterests(List.of(UserField.ECONOMY)); // 관심 카테고리 1개: 항상 경제
        userId = userRepository.save(user).getId();
        baseTime = LocalDateTime.now().minusDays(1);
    }

    @AfterEach
    void tearDown() {
        // FK 순서대로 삭제
        rewardHistoryRepository.deleteAllInBatch();
        attendanceRepository.deleteAllInBatch();
        readContentRepository.deleteAllInBatch();
        missionRepository.deleteAllInBatch();
        contentRepository.deleteAllInBatch();
        jdbcTemplate.update("DELETE FROM user_interests"); // 유저를 참조하므로 유저보다 먼저 (전용 레포지토리 없음)
        userRepository.deleteAllInBatch();
    }

    /** minutesAgo가 작을수록 최신 글 */
    private Content saveContent(ContentCategory category, ContentLevel level, int minutesAgo) {
        return contentRepository.save(Content.builder()
                .title("글")
                .content("본문")
                .contentDate(baseTime)
                .contentCategory(category)
                .contentLevel(level)
                .batchTime(baseTime.minusMinutes(minutesAgo))
                .build());
    }

    @Test
    @DisplayName("홈 추천에 남아 있는 글과 이미 읽은 글을 빼고 가장 최신 글을 다음 글로 준다")
    void excludesHomeAndReadContents() {
        // given: 경제 초급 글 5개 (0이 가장 최신)
        Content current = saveContent(ContentCategory.ECONOMY, ContentLevel.BEGINNER, 0);
        Content home1 = saveContent(ContentCategory.ECONOMY, ContentLevel.BEGINNER, 1);
        Content home2 = saveContent(ContentCategory.ECONOMY, ContentLevel.BEGINNER, 2);
        Content home3 = saveContent(ContentCategory.ECONOMY, ContentLevel.BEGINNER, 3);
        Content expected = saveContent(ContentCategory.ECONOMY, ContentLevel.BEGINNER, 4);
        saveContent(ContentCategory.ECONOMY, ContentLevel.INTERMEDIATE, 0); // 난이도 다름
        saveContent(ContentCategory.POLITICS, ContentLevel.BEGINNER, 0);     // 카테고리 다름

        // when: 가장 최신 글을 읽음 → 홈 추천은 그다음 3개(home1~3)가 됨
        ContentDetailResponse response = contentService.getContentDetailWithCount(userId, current.getContentId(), false);

        // then
        assertThat(response.nextContentId()).isEqualTo(expected.getContentId());
    }

    @Test
    @DisplayName("조건에 맞는 글이 홈 추천 글밖에 없으면 다음 글은 없다")
    void onlyHomeContents_noNext() {
        // given
        Content current = saveContent(ContentCategory.ECONOMY, ContentLevel.BEGINNER, 0);
        saveContent(ContentCategory.ECONOMY, ContentLevel.BEGINNER, 1);
        saveContent(ContentCategory.ECONOMY, ContentLevel.BEGINNER, 2);
        saveContent(ContentCategory.ECONOMY, ContentLevel.BEGINNER, 3);

        // when
        ContentDetailResponse response = contentService.getContentDetailWithCount(userId, current.getContentId(), false);

        // then
        assertThat(response.nextContentId()).isNull();
    }
}