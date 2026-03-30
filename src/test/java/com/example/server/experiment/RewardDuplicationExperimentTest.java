package com.example.server.experiment;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.example.server.domain.attendance.scheduler.AttendanceScheduler;
import com.example.server.domain.auth.enums.OAuthProvider;
import com.example.server.domain.content.entity.Content;
import com.example.server.domain.content.entity.vo.ContentCategory;
import com.example.server.domain.content.entity.vo.ContentLevel;
import com.example.server.domain.content.repository.ContentRepository;
import com.example.server.domain.content.service.ContentService;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.support.IntegrationTestSupport;
import org.springframework.test.context.TestPropertySource;

/**
 * 개선 전/후 비교용 측정 실험. assert 없이 결과만 build/experiment-result.txt 에 기록한다.
 * 개선 전 코드와 개선 후 코드에서 각각 실행해 숫자를 비교한다.
 */
@Disabled("측정용, 수동 실행")
@TestPropertySource(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
class RewardDuplicationExperimentTest extends IntegrationTestSupport {

    private static final int THREADS = 10;  // 한 번에 동시에 보내는 요청 수
    private static final int ROUNDS = 20;   // 실험 반복 횟수 (매 회 새 유저)
    private static final Path RESULT = Path.of("build", "experiment-result.txt");

    @Autowired private ContentService contentService;
    @Autowired private AttendanceScheduler attendanceScheduler;
    @Autowired private UserRepository userRepository;
    @Autowired private ContentRepository contentRepository;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private EntityManagerFactory entityManagerFactory;

    @BeforeAll
    static void resetResultFile() throws IOException {
        Files.createDirectories(RESULT.getParent());
        Files.writeString(RESULT, "실험 시각: " + LocalDateTime.now()
                + " / 동시 요청 " + THREADS + "건 x " + ROUNDS + "회\n\n");
    }

    @AfterEach
    void tearDown() {
        for (String table : List.of("read_content", "reward_history", "attendance", "mission", "content", "users")) {
            jdbcTemplate.update("DELETE FROM " + table);
        }
    }

    @Test
    void e1_글_상세_동시_진입() throws Exception {
        Stats stats = new Stats("E1 글 상세 첫 진입 동시 요청 (읽기 보상)");
        for (int r = 0; r < ROUNDS; r++) {
            Long userId = createUser(0, 0);
            Long contentId = createContent();
            runConcurrently(stats, () -> contentService.getContentDetailWithCount(userId, contentId, false));
            stats.addGrants(countHistory(userId, "READ_THE_CONTENT"));
        }
        stats.write();
    }

    @Test
    void e2_탐색_화면_동시_첫_진입() throws Exception {
        Stats stats = new Stats("E2 탐색 화면 첫 진입 동시 요청 (일일 출석 보상)");
        for (int r = 0; r < ROUNDS; r++) {
            Long userId = createUser(0, 0);
            runConcurrently(stats, () -> contentService.getExplore(userId, 0, 10));
            stats.addGrants(countHistory(userId, "ATTENDANCE_COMPLETED_TODAY"));
        }
        stats.write();
    }

    @Test
    void e3_광고_해제_동시_요청() throws Exception {
        Stats stats = new Stats("E3 같은 글 광고 해제 동시 요청 (광고 보상)");
        for (int r = 0; r < ROUNDS; r++) {
            Long userId = createUser(0, 0);
            Long contentId = createContent();
            runConcurrently(stats, () -> contentService.watchAdAndRewardUnLockContent(userId, contentId));
            stats.addGrants(countHistory(userId, "WATCH_ADS_COMPLETED"));
            stats.addFinalPoint(point(userId));
        }
        stats.write();
    }

    @Test
    void e4_광고_해제_순차_재요청() throws Exception {
        Stats stats = new Stats("E4 같은 글 광고 해제를 순서대로 2번 (응답 유실 후 재시도)");
        for (int r = 0; r < ROUNDS; r++) {
            Long userId = createUser(0, 0);
            Long contentId = createContent();
            for (int i = 0; i < 2; i++) {
                long start = System.nanoTime();
                try {
                    contentService.watchAdAndRewardUnLockContent(userId, contentId);
                } catch (Exception e) {
                    stats.addFailure();
                }
                stats.addLatency(System.nanoTime() - start);
            }
            stats.addGrants(countHistory(userId, "WATCH_ADS_COMPLETED"));
            stats.addFinalPoint(point(userId));
        }
        stats.write();
    }

    @Test
    void e5_주간_보너스_레벨업_반영() throws Exception {
        // 경험치 95 + 주간 보너스(경험치 10) = 105 → LEVEL_2 기준(100)을 넘는다
        Stats stats = new Stats("E5 주간 보너스로 레벨 기준을 넘었을 때 레벨 갱신");
        LocalDate lastMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(1);
        List<Long> userIds = new ArrayList<>();
        for (int r = 0; r < ROUNDS; r++) {
            Long userId = createUser(0, 95);
            jdbcTemplate.update("UPDATE users SET attendance_count = 7 WHERE user_id = ?", userId);
            for (int d = 0; d < 7; d++) {
                jdbcTemplate.update(
                        "INSERT INTO attendance (user_id, attendance_date, created_at, updated_at, deleted) VALUES (?, ?, ?, ?, 0)",
                        userId, lastMonday.plusDays(d), LocalDateTime.now(), LocalDateTime.now());
            }
            userIds.add(userId);
        }
        long start = System.nanoTime();
        attendanceScheduler.checkAttendanceForOneWeekAndResetAttendanceCount();
        stats.addLatency(System.nanoTime() - start);

        int leveledUp = 0;
        for (Long userId : userIds) {
            stats.addGrants(countHistory(userId, "ATTENDANCE_COMPLETED_THIS_WEEK"));
            String level = jdbcTemplate.queryForObject(
                    "SELECT character_level FROM users WHERE user_id = ?", String.class, userId);
            if ("LEVEL_2".equals(level)) {
                leveledUp++;
            }
        }
        stats.note("레벨 기준을 넘은 유저 " + ROUNDS + "명 중 레벨이 갱신된 유저: " + leveledUp + "명");
        stats.write();
    }

    @Test
    void e6_주간_배치_두_번_실행() throws Exception {
        Stats stats = new Stats("E6 주간 배치를 두 번 실행 (재실행 시 중복 지급)");
        LocalDate lastMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(1);
        List<Long> userIds = new ArrayList<>();
        for (int r = 0; r < ROUNDS; r++) {
            Long userId = createUser(0, 0);
            // 개선 전 배치는 attendance_count, 개선 후 배치는 attendance 테이블을 보므로 둘 다 세팅
            jdbcTemplate.update("UPDATE users SET attendance_count = 7 WHERE user_id = ?", userId);
            for (int d = 0; d < 7; d++) {
                jdbcTemplate.update(
                        "INSERT INTO attendance (user_id, attendance_date, created_at, updated_at, deleted) VALUES (?, ?, ?, ?, 0)",
                        userId, lastMonday.plusDays(d), LocalDateTime.now(), LocalDateTime.now());
            }
            userIds.add(userId);
        }
        for (int i = 0; i < 2; i++) {
            long start = System.nanoTime();
            try {
                attendanceScheduler.checkAttendanceForOneWeekAndResetAttendanceCount();
            } catch (Exception e) {
                stats.addFailure();
            }
            stats.addLatency(System.nanoTime() - start);
        }
        for (Long userId : userIds) {
            stats.addGrants(countHistory(userId, "ATTENDANCE_COMPLETED_THIS_WEEK"));
        }
        stats.write();
    }

    @Test
    void e7_다른_유저_글_상세_동시_진입() throws Exception {
        Stats stats = new Stats("E7 서로 다른 유저 " + THREADS + "명이 글 상세 동시 진입 (락 영향 범위)");
        warmUp();
        for (int r = 0; r < ROUNDS; r++) {
            Long contentId = createContent();
            List<Action> tasks = new ArrayList<>();
            List<Long> userIds = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                Long userId = createUser(0, 0);
                userIds.add(userId);
                tasks.add(() -> contentService.getContentDetailWithCount(userId, contentId, false));
            }
            runConcurrently(stats, tasks);
            for (Long userId : userIds) {
                stats.addGrants(countHistory(userId, "READ_THE_CONTENT"));
            }
        }
        stats.write();
    }

    @Test
    void e8_다른_유저_광고_해제_동시_요청() throws Exception {
        Stats stats = new Stats("E8 서로 다른 유저 " + THREADS + "명이 광고 해제 동시 요청 (락 영향 범위)");
        warmUp();
        for (int r = 0; r < ROUNDS; r++) {
            Long contentId = createContent();
            List<Action> tasks = new ArrayList<>();
            List<Long> userIds = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                Long userId = createUser(0, 0);
                userIds.add(userId);
                tasks.add(() -> contentService.watchAdAndRewardUnLockContent(userId, contentId));
            }
            runConcurrently(stats, tasks);
            for (Long userId : userIds) {
                stats.addGrants(countHistory(userId, "WATCH_ADS_COMPLETED"));
            }
        }
        stats.write();
    }

    @Test
    void e9_광고_해제_순차_단건() throws Exception {
        // 동시 요청 없이 1건씩 보낸다. 여기서도 느려졌다면 경합이 아니라 요청당 작업이 늘어난 것
        Stats stats = new Stats("E9 광고 해제를 1건씩 순서대로 (경합 없음, 요청당 비용)");
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        warmUp();
        long totalStatements = 0;
        int requests = ROUNDS * THREADS;
        for (int r = 0; r < requests; r++) {
            Long userId = createUser(0, 0);
            Long contentId = createContent();
            statistics.clear();
            long start = System.nanoTime();
            try {
                contentService.watchAdAndRewardUnLockContent(userId, contentId);
            } catch (Exception e) {
                stats.addFailure();
            }
            stats.addLatency(System.nanoTime() - start);
            totalStatements += statistics.getPrepareStatementCount();
            stats.addGrants(countHistory(userId, "WATCH_ADS_COMPLETED"));
        }
        stats.note(String.format("요청당 SQL 실행 수: %.1f개", (double) totalStatements / requests));
        stats.write();
    }

    @Test
    void e10_다른_유저_다른_글_광고_해제_동시_요청() throws Exception {
        // E8 과 같지만 유저마다 다른 글을 해제한다. E8 보다 확연히 빠르면 같은 글(공유 자원)에서 경합이 있다는 뜻
        Stats stats = new Stats("E10 서로 다른 유저 " + THREADS + "명이 각자 다른 글 광고 해제 동시 요청");
        warmUp();
        for (int r = 0; r < ROUNDS; r++) {
            List<Action> tasks = new ArrayList<>();
            List<Long> userIds = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                Long userId = createUser(0, 0);
                Long contentId = createContent();
                userIds.add(userId);
                tasks.add(() -> contentService.watchAdAndRewardUnLockContent(userId, contentId));
            }
            runConcurrently(stats, tasks);
            for (Long userId : userIds) {
                stats.addGrants(countHistory(userId, "WATCH_ADS_COMPLETED"));
            }
        }
        stats.write();
    }

    @Test
    void e11_주간_배치_확장성() throws Exception {
        // 대상 유저 수를 늘려 가며 주간 배치 1회 실행 시간과 SQL 수를 잰다
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        LocalDate lastMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(1);
        StringBuilder sb = new StringBuilder("[E11 주간 배치 확장성 (대상 유저 수별 배치 1회 실행)]\n");

        // 첫 100명은 JIT 워밍업용이라 결과에 기록하지 않는다
        int[] userCounts = {100, 100, 1_000, 5_000};
        for (int round = 0; round < userCounts.length; round++) {
            int userCount = userCounts[round];
            List<Long> userIds = new ArrayList<>();
            for (int i = 0; i < userCount; i++) {
                userIds.add(createUser(0, 0));
            }
            // 개선 전 배치는 attendance_count, 개선 후 배치는 attendance 테이블을 보므로 둘 다 세팅
            jdbcTemplate.update("UPDATE users SET attendance_count = 7");
            List<Object[]> rows = new ArrayList<>();
            LocalDateTime now = LocalDateTime.now();
            for (Long userId : userIds) {
                for (int d = 0; d < 7; d++) {
                    rows.add(new Object[] {userId, lastMonday.plusDays(d), now, now});
                }
            }
            jdbcTemplate.batchUpdate(
                    "INSERT INTO attendance (user_id, attendance_date, created_at, updated_at, deleted) VALUES (?, ?, ?, ?, 0)",
                    rows);

            statistics.clear();
            long start = System.nanoTime();
            attendanceScheduler.checkAttendanceForOneWeekAndResetAttendanceCount();
            long elapsedMs = (System.nanoTime() - start) / 1_000_000;
            long statements = statistics.getPrepareStatementCount();

            Integer granted = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM reward_history WHERE reason = 'ATTENDANCE_COMPLETED_THIS_WEEK'", Integer.class);
            if (round > 0) {
                sb.append(String.format("  대상 %,d명: 배치 %,dms (유저당 %.2fms) / 지급 %,d명 / SQL %,d개%n",
                        userCount, elapsedMs, (double) elapsedMs / userCount, granted, statements));
            }

            tearDown();
        }
        sb.append("\n");
        System.out.print(sb);
        Files.writeString(RESULT, sb, StandardOpenOption.APPEND);
    }

    // JIT 워밍업. 첫 실행은 느려서 측정에서 뺀다
    private void warmUp() throws Exception {
        Stats ignored = new Stats("warm-up");
        for (int r = 0; r < 3; r++) {
            Long contentId = createContent();
            List<Action> tasks = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                Long userId = createUser(0, 0);
                tasks.add(() -> contentService.getContentDetailWithCount(userId, contentId, false));
            }
            runConcurrently(ignored, tasks);
        }
    }

    // ---------- 공통 ----------

    // 개선 전(void) / 개선 후(응답 객체) 반환 타입이 달라도 둘 다 받을 수 있게 void 로 받는다
    @FunctionalInterface
    private interface Action {
        void run() throws Exception;
    }

    private void runConcurrently(Stats stats, Action task) throws Exception {
        List<Action> tasks = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            tasks.add(task);
        }
        runConcurrently(stats, tasks);
    }

    private void runConcurrently(Stats stats, List<Action> tasks) throws Exception {
        int threads = tasks.size();
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Long>> futures = new ArrayList<>();
        for (Action task : tasks) {
            futures.add(executor.submit(() -> {
                ready.countDown();
                start.await();
                long begin = System.nanoTime();
                try {
                    task.run();
                    return System.nanoTime() - begin;
                } catch (Exception e) {
                    stats.addFailure();
                    return -1L;
                }
            }));
        }
        ready.await();
        long roundBegin = System.nanoTime();
        start.countDown();
        for (Future<Long> f : futures) {
            long elapsed = f.get();
            if (elapsed >= 0) {
                stats.addLatency(elapsed);
            }
        }
        stats.addRound(threads, System.nanoTime() - roundBegin);
        executor.shutdown();
        executor.awaitTermination(30, TimeUnit.SECONDS);
    }

    private Long createUser(int point, int exp) {
        User user = userRepository.save(User.builder()
                .name("tester")
                .provider(OAuthProvider.KAKAO)
                .providerId("p-" + System.nanoTime())
                .point(point)
                .exp(exp)
                .build());
        return user.getId();
    }

    private Long createContent() {
        Content content = contentRepository.save(Content.builder()
                .title("title")
                .content("body")
                .contentDate(LocalDateTime.now())
                .contentCategory(ContentCategory.values()[0])
                .contentLevel(ContentLevel.values()[0])
                .batchTime(LocalDateTime.now())
                .build());
        return content.getContentId();
    }

    private int countHistory(Long userId, String reason) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM reward_history WHERE user_id = ? AND reason = ?", Integer.class, userId, reason);
        return count == null ? 0 : count;
    }

    private int point(Long userId) {
        return jdbcTemplate.queryForObject("SELECT point FROM users WHERE user_id = ?", Integer.class, userId);
    }

    private static class Stats {
        private final String title;
        private final List<Integer> grants = Collections.synchronizedList(new ArrayList<>());
        private final List<Integer> finalPoints = Collections.synchronizedList(new ArrayList<>());
        private final List<Long> latencies = Collections.synchronizedList(new ArrayList<>());
        private final List<String> notes = new ArrayList<>();
        private int failures = 0;
        private long roundRequests = 0;
        private long roundNanos = 0;

        Stats(String title) { this.title = title; }

        void addGrants(int n) { grants.add(n); }
        void addFinalPoint(int p) { finalPoints.add(p); }
        void addLatency(long nanos) { latencies.add(nanos); }
        synchronized void addFailure() { failures++; }
        void note(String s) { notes.add(s); }
        synchronized void addRound(int requests, long nanos) { roundRequests += requests; roundNanos += nanos; }

        void write() throws IOException {
            int total = grants.stream().mapToInt(Integer::intValue).sum();
            long duplicatedRounds = grants.stream().filter(g -> g > 1).count();
            int extra = grants.stream().mapToInt(g -> Math.max(0, g - 1)).sum();

            StringBuilder sb = new StringBuilder();
            sb.append("[").append(title).append("]\n");
            sb.append("  보상 지급 횟수 합계: ").append(total)
                    .append(" (기대값 ").append(grants.size()).append(")\n");
            sb.append("  중복 지급이 발생한 회차: ").append(duplicatedRounds).append(" / ").append(grants.size()).append("\n");
            sb.append("  초과 지급 건수: ").append(extra).append("\n");
            sb.append("  실패(예외) 요청 수: ").append(failures).append("\n");
            if (!finalPoints.isEmpty()) {
                sb.append("  회차별 최종 포인트: ").append(finalPoints).append("\n");
            }
            if (!latencies.isEmpty()) {
                List<Long> sorted = new ArrayList<>(latencies);
                Collections.sort(sorted);
                double avg = sorted.stream().mapToLong(Long::longValue).average().orElse(0) / 1_000_000.0;
                double p50 = sorted.get((int) Math.ceil(sorted.size() * 0.50) - 1) / 1_000_000.0;
                double p95 = sorted.get((int) Math.ceil(sorted.size() * 0.95) - 1) / 1_000_000.0;
                sb.append(String.format("  응답 시간(성공 요청): 평균 %.1fms / p50 %.1fms / p95 %.1fms%n", avg, p50, p95));
            }
            if (roundNanos > 0) {
                sb.append(String.format("  처리량: %.0f req/s (동시 요청 묶음 기준)%n", roundRequests / (roundNanos / 1_000_000_000.0)));
            }
            notes.forEach(n -> sb.append("  ").append(n).append("\n"));
            sb.append("\n");

            System.out.print(sb);
            Files.writeString(RESULT, sb, StandardOpenOption.APPEND);
        }
    }
}