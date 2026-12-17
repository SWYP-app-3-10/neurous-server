package com.example.server.domain.content.service;

import static org.assertj.core.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.example.server.domain.auth.enums.OAuthProvider;
import com.example.server.domain.content.entity.Content;
import com.example.server.domain.content.entity.vo.ContentCategory;
import com.example.server.domain.content.entity.vo.ContentLevel;
import com.example.server.domain.content.repository.ContentRepository;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.support.IntegrationTestSupport;

@Disabled("측정용, 수동 실행")
class ContentDetailConcurrentReadersIntegrationTest extends IntegrationTestSupport {

    private static final int READERS = 10;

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
    @DisplayName("서로 다른 유저들이 같은 글에 동시에 처음 들어와도 모두 성공하고, 조회수와 읽기 보상이 유저 수만큼 반영된다")
    void differentUsers_sameContent_concurrentFirstEntry() throws Exception {
        // given
        Long contentId = contentRepository.save(Content.builder()
                .title("title")
                .content("body")
                .contentDate(LocalDateTime.now())
                .contentCategory(ContentCategory.values()[0])
                .contentLevel(ContentLevel.values()[0])
                .batchTime(LocalDateTime.now())
                .build()).getContentId();
        List<Long> userIds = new ArrayList<>();
        for (int i = 0; i < READERS; i++) {
            userIds.add(userRepository.save(User.builder()
                    .name("reader")
                    .provider(OAuthProvider.KAKAO)
                    .providerId("reader-" + i + "-" + System.nanoTime())
                    .build()).getId());
        }

        // when: 서로 다른 유저 10명이 같은 글에 동시에 처음 들어온다
        ExecutorService executor = Executors.newFixedThreadPool(READERS);
        CountDownLatch ready = new CountDownLatch(READERS);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        for (Long userId : userIds) {
            futures.add(executor.submit(() -> {
                ready.countDown();
                start.await();
                contentService.getContentDetailWithCount(userId, contentId, false);
                return null;
            }));
        }
        ready.await();
        start.countDown();

        List<String> failures = new ArrayList<>();
        for (Future<?> f : futures) {
            try {
                f.get(30, TimeUnit.SECONDS);
            } catch (ExecutionException e) {
                failures.add(e.getCause().getClass().getSimpleName() + ": " + e.getCause().getMessage());
            }
        }
        executor.shutdown();

        // then
        Integer hits = jdbcTemplate.queryForObject(
                "SELECT hits FROM content WHERE content_id = ?", Integer.class, contentId);
        Integer rewards = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM reward_history WHERE reason = 'READ_THE_CONTENT'", Integer.class);

        assertThat(failures).as("실패한 요청").isEmpty();
        assertThat(hits).as("조회수").isEqualTo(READERS);
        assertThat(rewards).as("읽기 보상 지급 횟수").isEqualTo(READERS);
    }
}