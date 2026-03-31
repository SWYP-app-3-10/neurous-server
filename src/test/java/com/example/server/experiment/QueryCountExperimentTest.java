package com.example.server.experiment;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;

import com.example.server.domain.auth.enums.OAuthProvider;
import com.example.server.domain.content.entity.Content;
import com.example.server.domain.content.entity.vo.ContentCategory;
import com.example.server.domain.content.entity.vo.ContentLevel;
import com.example.server.domain.content.repository.ContentRepository;
import com.example.server.domain.content.service.ContentService;
import com.example.server.domain.quiz.dto.request.QuizSubmitRequest;
import com.example.server.domain.quiz.entity.Quiz;
import com.example.server.domain.quiz.entity.QuizChoice;
import com.example.server.domain.quiz.repository.QuizChoiceRepository;
import com.example.server.domain.quiz.repository.QuizRepository;
import com.example.server.domain.quiz.service.QuizService;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.support.IntegrationTestSupport;

/**
 * 보상 API 한 번 호출에 Hibernate 가 실행하는 SQL 개수와 목록을 기록한다.
 * 개선 전/후 코드에서 각각 실행해 늘어난 쿼리를 비교한다.
 */
@Disabled("측정용, 수동 실행")
@TestPropertySource(properties =
        "spring.jpa.properties.hibernate.session_factory.statement_inspector="
                + "com.example.server.experiment.QueryCountExperimentTest$SqlCollector")
class QueryCountExperimentTest extends IntegrationTestSupport {

    private static final Path RESULT = Path.of("build", "query-result.txt");

    @Autowired private ContentService contentService;
    @Autowired private QuizService quizService;
    @Autowired private UserRepository userRepository;
    @Autowired private ContentRepository contentRepository;
    @Autowired private QuizRepository quizRepository;
    @Autowired private QuizChoiceRepository quizChoiceRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    @BeforeAll
    static void resetResultFile() throws IOException {
        Files.createDirectories(RESULT.getParent());
        Files.writeString(RESULT, "실험 시각: " + LocalDateTime.now() + "\n\n");
    }

    @AfterEach
    void tearDown() {
        for (String table : List.of("quiz_solve", "quiz_choice", "quiz", "read_content", "reward_history",
                "attendance", "mission", "content", "users")) {
            jdbcTemplate.update("DELETE FROM " + table);
        }
    }

    @Test
    void q1_탐색_화면_첫_진입() throws Exception {
        Long userId = createUser(0);
        record("Q1 탐색 화면 첫 진입 (출석 보상)", () -> contentService.getExplore(userId, 0, 10));
    }

    @Test
    void q2_글_상세_첫_진입() throws Exception {
        Long userId = createUser(0);
        Long contentId = createContent();
        record("Q2 글 상세 첫 진입 (읽기 보상)", () -> contentService.getContentDetailWithCount(userId, contentId, false));
    }

    @Test
    void q3_글_상세_재진입() throws Exception {
        Long userId = createUser(0);
        Long contentId = createContent();
        contentService.getContentDetailWithCount(userId, contentId, false);
        record("Q3 글 상세 재진입 (보상 없음)", () -> contentService.getContentDetailWithCount(userId, contentId, false));
    }

    @Test
    void q4_광고_해제() throws Exception {
        Long userId = createUser(0);
        Long contentId = createContent();
        record("Q4 광고 해제 (광고 보상)", () -> contentService.watchAdAndRewardUnLockContent(userId, contentId));
    }

    @Test
    void q5_포인트_구매() throws Exception {
        Long userId = createUser(100);
        Long contentId = createContent();
        record("Q5 포인트 구매", () -> contentService.purchaseContentByPoint(userId, contentId));
    }

    @Test
    void q6_퀴즈_제출() throws Exception {
        Long userId = createUser(0);
        Long contentId = createContent();
        Long quizId = createQuiz(contentId);
        // 실제 흐름처럼 글을 먼저 읽는다 (측정에서 제외)
        contentService.getContentDetailWithCount(userId, contentId, false);
        Long readContentId = jdbcTemplate.queryForObject(
                "SELECT read_content_id FROM read_content WHERE user_id = ? AND content_id = ?", Long.class, userId, contentId);
        record("Q6 퀴즈 제출 (정답 보상)", () -> quizService.submit(userId, new QuizSubmitRequest(quizId, 1, readContentId)));
    }

    // ---------- 공통 ----------

    @FunctionalInterface
    private interface Action {
        void run() throws Exception;
    }

    private void record(String title, Action action) throws Exception {
        SqlCollector.start();
        try {
            action.run();
        } finally {
            SqlCollector.stop();
        }
        List<String> sqls = SqlCollector.collected();

        StringBuilder sb = new StringBuilder();
        sb.append("[").append(title).append("] SQL ").append(sqls.size()).append("개\n");
        for (int i = 0; i < sqls.size(); i++) {
            sb.append(String.format("  %2d. %s%n", i + 1, shorten(sqls.get(i))));
        }
        sb.append("\n");
        System.out.print(sb);
        Files.writeString(RESULT, sb, StandardOpenOption.APPEND);
    }

    // 컬럼 목록이 길어서 비교하기 쉽게 "select ... from 테이블 where ..." 형태로 줄인다
    private String shorten(String sql) {
        String s = sql.replaceAll("\\s+", " ").trim();
        String lower = s.toLowerCase();
        if (lower.startsWith("select")) {
            int from = lower.indexOf(" from ");
            if (from > 0) {
                s = "select ..." + s.substring(from);
            }
        }
        return s.length() > 160 ? s.substring(0, 160) + " ..." : s;
    }

    private Long createUser(int point) {
        return userRepository.save(User.builder()
                .name("tester")
                .provider(OAuthProvider.KAKAO)
                .providerId("q-" + System.nanoTime())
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

    private Long createQuiz(Long contentId) {
        Content content = contentRepository.findById(contentId).orElseThrow();
        Quiz quiz = quizRepository.save(Quiz.builder()
                .quizNum(1)
                .content(content)
                .question("question")
                .quizDiff(ContentLevel.values()[0])
                .quizCategory("category")
                .build());
        for (int no = 1; no <= 4; no++) {
            quizChoiceRepository.save(QuizChoice.builder()
                    .choiceNo(no)
                    .choiceText("choice " + no)
                    .isCorrect(no == 1)
                    .quiz(quiz)
                    .build());
        }
        return quiz.getQuizId();
    }

    /** Hibernate 가 실행하는 모든 SQL 을 가로채 기록한다. 측정 구간에서만 모은다. */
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