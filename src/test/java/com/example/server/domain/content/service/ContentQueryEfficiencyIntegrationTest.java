package com.example.server.domain.content.service;

import static org.assertj.core.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

import com.example.server.domain.auth.enums.OAuthProvider;
import com.example.server.domain.content.entity.Content;
import com.example.server.domain.content.entity.vo.ContentCategory;
import com.example.server.domain.content.entity.vo.ContentLevel;
import com.example.server.domain.content.repository.ContentRepository;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.support.IntegrationTestSupport;

/**
 * 보상 API 가 불필요한 쿼리를 실행하지 않는지 SQL 로그로 확인한다.
 */
@Disabled("측정용, 수동 실행")
@TestPropertySource(properties =
        "spring.jpa.properties.hibernate.session_factory.statement_inspector="
                + "com.example.server.domain.content.service.ContentQueryEfficiencyIntegrationTest$SqlCollector")
class ContentQueryEfficiencyIntegrationTest extends IntegrationTestSupport {

    @Autowired private ContentService contentService;
    @Autowired private UserRepository userRepository;
    @Autowired private ContentRepository contentRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    @AfterEach
    void tearDown() {
        for (String table : List.of("read_content", "reward_history", "mission", "content", "users")) {
            jdbcTemplate.update("DELETE FROM " + table);
        }
    }

    @Test
    @DisplayName("이미 읽은 글에 다시 들어가면 읽기 기록의 연관 테이블(퀴즈 풀이, 난이도 평가)을 조회하지 않는다")
    void reEntry_doesNotLoadReadContentAssociations() {
        // given: 한 번 읽어서 완독 처리된 상태
        Long userId = createUser(0);
        Long contentId = createContent();
        contentService.getContentDetailWithCount(userId, contentId, false);

        // when
        List<String> sqls = record(() -> contentService.getContentDetailWithCount(userId, contentId, false));

        // then
        assertThat(sqls).as("재진입 시 실행된 SQL")
                .noneMatch(sql -> sql.contains("from quiz_solve"))
                .noneMatch(sql -> sql.contains("from content_difficulty_evaluation"));
    }

    @Test
    @DisplayName("광고 해제는 이미 해제된 글인지 한 번만 확인한다")
    void watchAd_checksUnlockedOnlyOnce() {
        // given
        Long userId = createUser(0);
        Long contentId = createContent();

        // when
        List<String> sqls = record(() -> contentService.watchAdAndRewardUnLockContent(userId, contentId));

        // then
        long readContentSelects = sqls.stream()
                .filter(sql -> sql.startsWith("select") && sql.contains("from read_content"))
                .count();
        assertThat(readContentSelects).as("read_content 조회 횟수 / 실행된 SQL: " + sqls).isEqualTo(1);
    }

    // ---------- 공통 ----------

    private List<String> record(Runnable action) {
        SqlCollector.start();
        try {
            action.run();
        } finally {
            SqlCollector.stop();
        }
        return SqlCollector.collected().stream()
                .map(sql -> sql.replaceAll("\\s+", " ").trim().toLowerCase())
                .toList();
    }

    private Long createUser(int point) {
        return userRepository.save(User.builder()
                .name("tester")
                .provider(OAuthProvider.KAKAO)
                .providerId("qe-" + System.nanoTime())
                .point(point)
                .build()).getId();
    }

    private Long createContent() {
        return contentRepository.save(Content.builder()
                .title("title")
                .content("body")
                .contentDate(LocalDateTime.now())
                .contentCategory(ContentCategory.values()[0])
                .contentLevel(ContentLevel.values()[0])
                .batchTime(LocalDateTime.now())
                .build()).getContentId();
    }

    /** Hibernate 가 실행하는 SQL 을 측정 구간에서만 모은다. */
    public static class SqlCollector implements StatementInspector {

        private static final List<String> SQLS = Collections.synchronizedList(new ArrayList<>());
        private static volatile boolean enabled = false;

        static void start() {
            SQLS.clear();
            enabled = true;
        }

        static void stop() {
            enabled = false;
        }

        static List<String> collected() {
            return new ArrayList<>(SQLS);
        }

        @Override
        public String inspect(String sql) {
            if (enabled) {
                SQLS.add(sql);
            }
            return sql;
        }
    }
}