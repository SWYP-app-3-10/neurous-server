package com.example.server.experiment;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import javax.sql.DataSource;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.example.server.domain.auth.enums.OAuthProvider;
import com.example.server.domain.content.entity.Content;
import com.example.server.domain.content.entity.vo.ContentCategory;
import com.example.server.domain.content.entity.vo.ContentLevel;
import com.example.server.domain.content.repository.ContentRepository;
import com.example.server.domain.content.service.ContentService;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.support.IntegrationTestSupport;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;

/**
 * 요청 하나가 실행되는 동안 동시에 잡고 있는 DB 커넥션의 최대 개수를 잰다.
 * 요청은 한 번에 하나씩만 보내므로, 풀의 활성 커넥션 수 = 그 요청이 쓰는 커넥션 수다.
 */
@Disabled("측정용, 수동 실행")
class ConnectionUsageExperimentTest extends IntegrationTestSupport {

    private static final int REPEAT = 50;
    private static final Path RESULT = Path.of("build", "connection-result.txt");

    @Autowired private ContentService contentService;
    @Autowired private UserRepository userRepository;
    @Autowired private ContentRepository contentRepository;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private DataSource dataSource;

    @BeforeAll
    static void resetResultFile() throws IOException {
        Files.createDirectories(RESULT.getParent());
        Files.writeString(RESULT, "실험 시각: " + LocalDateTime.now() + " / 요청 " + REPEAT + "건을 1건씩 실행\n\n");
    }

    @AfterEach
    void tearDown() {
        for (String table : List.of("read_content", "reward_history", "attendance", "mission", "content", "users")) {
            jdbcTemplate.update("DELETE FROM " + table);
        }
    }

    @Test
    void c1_탐색_화면_첫_진입() throws Exception {
        measure("C1 탐색 화면 첫 진입 (출석 보상 포함)", () -> {
            Long userId = createUser();
            return () -> contentService.getExplore(userId, 0, 10);
        });
    }

    @Test
    void c2_글_상세_첫_진입() throws Exception {
        measure("C2 글 상세 첫 진입 (읽기 보상 포함)", () -> {
            Long userId = createUser();
            Long contentId = createContent();
            return () -> contentService.getContentDetailWithCount(userId, contentId, false);
        });
    }

    @Test
    void c3_광고_해제() throws Exception {
        measure("C3 광고 해제 (광고 보상 포함)", () -> {
            Long userId = createUser();
            Long contentId = createContent();
            return () -> contentService.watchAdAndRewardUnLockContent(userId, contentId);
        });
    }

    // ---------- 공통 ----------

    @FunctionalInterface
    private interface Action {
        void run() throws Exception;
    }

    // 매 회 새 데이터를 만들고, 그 데이터로 실행할 요청을 돌려준다
    @FunctionalInterface
    private interface Scenario {
        Action prepare() throws Exception;
    }

    private void measure(String title, Scenario scenario) throws Exception {
        for (int i = 0; i < 5; i++) {  // 워밍업 (풀 초기화 포함)
            scenario.prepare().run();
        }
        Map<Integer, Integer> distribution = new TreeMap<>();
        int failures = 0;
        for (int i = 0; i < REPEAT; i++) {
            Action action = scenario.prepare();
            int peak;
            try {
                peak = peakConnections(action);
            } catch (Exception e) {
                failures++;
                continue;
            }
            distribution.merge(peak, 1, Integer::sum);
        }

        int max = distribution.keySet().stream().mapToInt(Integer::intValue).max().orElse(0);
        StringBuilder sb = new StringBuilder();
        sb.append("[").append(title).append("]\n");
        sb.append("  요청당 최대 동시 커넥션 수: ").append(max).append("개\n");
        sb.append("  분포 (커넥션 수=요청 수): ").append(distribution).append("\n");
        sb.append("  실패(예외) 요청 수: ").append(failures).append("\n\n");
        System.out.print(sb);
        Files.writeString(RESULT, sb, StandardOpenOption.APPEND);
    }

    // 요청을 실행하는 동안 별도 스레드가 풀의 활성 커넥션 수를 계속 읽어 최댓값을 기록한다
    private int peakConnections(Action action) throws Exception {
        HikariPoolMXBean pool = ((HikariDataSource) dataSource).getHikariPoolMXBean();
        AtomicBoolean running = new AtomicBoolean(true);
        AtomicInteger peak = new AtomicInteger(0);
        CountDownLatch samplerStarted = new CountDownLatch(1);

        Thread sampler = new Thread(() -> {
            samplerStarted.countDown();
            while (running.get()) {
                peak.accumulateAndGet(pool.getActiveConnections(), Math::max);
            }
        });
        sampler.start();
        samplerStarted.await();
        try {
            action.run();
        } finally {
            running.set(false);
            sampler.join();
        }
        return peak.get();
    }

    private Long createUser() {
        return userRepository.save(User.builder()
                .name("tester")
                .provider(OAuthProvider.KAKAO)
                .providerId("c-" + System.nanoTime())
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
}