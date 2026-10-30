package com.example.server.domain.content.service;

import static org.assertj.core.api.SoftAssertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import javax.sql.DataSource;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.example.server.domain.auth.enums.OAuthProvider;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.support.IntegrationTestSupport;
import com.zaxxer.hikari.HikariDataSource;

@Disabled("측정용, 수동 실행")
class ExploreConnectionPoolIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private ContentService contentService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataSource dataSource;

    @AfterEach
    void tearDown() {
        for (String table : List.of("reward_history", "attendance", "users")) {
            jdbcTemplate.update("DELETE FROM " + table);
        }
    }

    @Test
    @DisplayName("커넥션 풀 크기만큼 탐색 화면 첫 진입이 동시에 들어와도 모두 바로 응답하고 출석 보상은 한 번 지급된다")
    void concurrentExplore_upToPoolSize_doesNotExhaustPool() throws Exception {
        // 동시 요청 수 = 커넥션 풀 크기 (Hikari 기본값 10)
        int threads = ((HikariDataSource) dataSource).getMaximumPoolSize();
        Long userId = userRepository.save(User.builder()
                .name("tester")
                .provider(OAuthProvider.KAKAO)
                .providerId("explore-pool")
                .build()).getId();

        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Long>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(executor.submit(() -> {
                ready.countDown();
                start.await();
                long begin = System.nanoTime();
                contentService.getExplore(userId, 0, 10);
                return (System.nanoTime() - begin) / 1_000_000;
            }));
        }
        ready.await();
        start.countDown();

        long slowestMillis = 0;
        for (Future<Long> f : futures) {
            slowestMillis = Math.max(slowestMillis, f.get(60, TimeUnit.SECONDS));
        }
        executor.shutdown();

        Integer rewardCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM reward_history WHERE user_id = ? AND reason = 'ATTENDANCE_COMPLETED_TODAY'",
                Integer.class, userId);

        final long slowest = slowestMillis;
        assertSoftly(softly -> {
            // 커넥션을 기다리다 30초(connectionTimeout) 만에 실패하면 여기서 걸린다
            softly.assertThat(slowest).as("가장 느린 요청의 응답 시간(ms)").isLessThan(5_000);
            // 커넥션 획득 실패를 try/catch 가 삼키면 보상이 조용히 빠진다
            softly.assertThat(rewardCount).as("출석 보상 지급 횟수").isEqualTo(1);
        });
    }
}