package com.example.server.global.db;

import static org.assertj.core.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import javax.sql.DataSource;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.example.server.domain.auth.enums.OAuthProvider;
import com.example.server.domain.content.entity.Content;
import com.example.server.domain.content.entity.vo.ContentCategory;
import com.example.server.domain.content.entity.vo.ContentLevel;
import com.example.server.domain.content.repository.ContentRepository;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.support.IntegrationTestSupport;

/**
 * "락은 트랜잭션의 첫 쿼리" 규칙의 근거를 MySQL(REPEATABLE READ)에서 확인한다.
 * 일반 SELECT 를 먼저 하면 그 시점에 스냅샷이 만들어져서,
 * 나중에 락을 얻어도 앞 트랜잭션이 커밋한 데이터가 보이지 않는다.
 */
@Disabled("측정용, 수동 실행")
@EnabledIfSystemProperty(named = "test.db", matches = "mysql")
class LockOrderSnapshotIntegrationTest extends IntegrationTestSupport {

    private static final String LOCK_USER = "SELECT user_id FROM users WHERE user_id = ? FOR UPDATE";
    private static final String COUNT_READ = "SELECT COUNT(*) FROM read_content WHERE user_id = ? AND content_id = ?";
    private static final String INSERT_READ =
            "INSERT INTO read_content (user_id, content_id, read_at, is_completed, deleted) VALUES (?, ?, ?, 1, 0)";

    @Autowired private DataSource dataSource;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private UserRepository userRepository;
    @Autowired private ContentRepository contentRepository;

    private TransactionTemplate tx;
    private Long userId;
    private Long contentId;

    @BeforeEach
    void setUp() {
        // JPA 영속성 컨텍스트 영향 없이 DB 동작만 보려고 JDBC 트랜잭션을 쓴다
        tx = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        userId = userRepository.save(User.builder()
                .name("tester")
                .provider(OAuthProvider.KAKAO)
                .providerId("snap-" + System.nanoTime())
                .build()).getId();
        contentId = contentRepository.save(Content.builder()
                .title("title")
                .content("body")
                .contentDate(LocalDateTime.now())
                .contentCategory(ContentCategory.values()[0])
                .contentLevel(ContentLevel.values()[0])
                .batchTime(LocalDateTime.now())
                .build()).getContentId();
    }

    @AfterEach
    void tearDown() {
        for (String table : List.of("read_content", "content", "users")) {
            jdbcTemplate.update("DELETE FROM " + table);
        }
    }

    @Test
    @DisplayName("일반 조회를 먼저 하고 락을 나중에 잡으면, 락을 얻은 뒤에도 앞 요청이 커밋한 읽기 기록이 보이지 않는다")
    void lockAfterRead_seesStaleSnapshot() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch firstInserted = new CountDownLatch(1);
        CountDownLatch secondReadDone = new CountDownLatch(1);

        // 요청 1: 락을 잡고 읽기 기록을 저장한 뒤, 요청 2 가 조회할 때까지 기다렸다가 커밋
        Future<?> first = executor.submit(() -> tx.executeWithoutResult(status -> {
            jdbcTemplate.queryForObject(LOCK_USER, Long.class, userId);
            jdbcTemplate.update(INSERT_READ, userId, contentId, LocalDateTime.now());
            firstInserted.countDown();
            await(secondReadDone);
        }));

        // 요청 2 (잘못된 순서): 일반 조회 → 락 → 다시 조회
        Future<Integer> second = executor.submit(() -> tx.execute(status -> {
            await(firstInserted);
            jdbcTemplate.queryForObject(COUNT_READ, Integer.class, userId, contentId); // 여기서 스냅샷이 만들어진다
            secondReadDone.countDown();
            jdbcTemplate.queryForObject(LOCK_USER, Long.class, userId);              // 요청 1 이 커밋할 때까지 대기
            return jdbcTemplate.queryForObject(COUNT_READ, Integer.class, userId, contentId);
        }));

        first.get(30, TimeUnit.SECONDS);
        Integer seenAfterLock = second.get(30, TimeUnit.SECONDS);
        executor.shutdown();

        Integer actual = jdbcTemplate.queryForObject(COUNT_READ, Integer.class, userId, contentId);
        assertThat(actual).as("실제로 DB 에 커밋된 읽기 기록").isEqualTo(1);
        assertThat(seenAfterLock).as("락을 얻은 뒤 요청 2 가 본 읽기 기록").isEqualTo(0);
    }

    @Test
    @DisplayName("락을 첫 쿼리로 잡으면, 락을 얻은 뒤 조회에서 앞 요청이 커밋한 읽기 기록이 보인다")
    void lockFirst_seesCommittedData() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch firstInserted = new CountDownLatch(1);

        // 요청 1: 락을 잡고 읽기 기록을 저장한 뒤, 요청 2 가 락을 기다리게 잠시 쥐고 있다가 커밋
        Future<?> first = executor.submit(() -> tx.executeWithoutResult(status -> {
            jdbcTemplate.queryForObject(LOCK_USER, Long.class, userId);
            jdbcTemplate.update(INSERT_READ, userId, contentId, LocalDateTime.now());
            firstInserted.countDown();
            sleep(300);
        }));

        // 요청 2 (올바른 순서): 락 → 조회
        Future<Integer> second = executor.submit(() -> tx.execute(status -> {
            await(firstInserted);
            jdbcTemplate.queryForObject(LOCK_USER, Long.class, userId);              // 요청 1 이 커밋할 때까지 대기
            return jdbcTemplate.queryForObject(COUNT_READ, Integer.class, userId, contentId);
        }));

        first.get(30, TimeUnit.SECONDS);
        Integer seenAfterLock = second.get(30, TimeUnit.SECONDS);
        executor.shutdown();

        assertThat(seenAfterLock).as("락을 얻은 뒤 요청 2 가 본 읽기 기록").isEqualTo(1);
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("대기 시간 초과");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}