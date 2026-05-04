package com.example.server.domain.quiz.service;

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

import com.example.server.domain.attendance.repository.AttendanceRepository;
import com.example.server.domain.content.entity.ReadContent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.example.server.domain.auth.enums.OAuthProvider;
import com.example.server.domain.content.entity.Content;
import com.example.server.domain.content.entity.vo.ContentCategory;
import com.example.server.domain.content.entity.vo.ContentLevel;
import com.example.server.domain.content.repository.ContentRepository;
import com.example.server.domain.content.repository.ReadContentRepository;
import com.example.server.domain.content.service.ContentService;
import com.example.server.domain.mission.repository.MissionRepository;
import com.example.server.domain.quiz.dto.request.QuizSubmitRequest;
import com.example.server.domain.quiz.dto.response.QuizSubmitResponse;
import com.example.server.domain.quiz.entity.Quiz;
import com.example.server.domain.quiz.entity.QuizChoice;
import com.example.server.domain.quiz.repository.QuizChoiceRepository;
import com.example.server.domain.quiz.repository.QuizRepository;
import com.example.server.domain.quiz.repository.QuizSolveRepository;
import com.example.server.domain.reward.entity.vo.HistoryMessage;
import com.example.server.domain.reward.repository.RewardHistoryRepository;
import com.example.server.domain.reward.service.command.PointExperienceProvisionInformation;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.global.exception.model.ConflictException;
import com.example.server.support.IntegrationTestSupport;

// 클래스에 @Transactional을 붙이지 않음: 서비스의 트랜잭션이 실제로 커밋돼야 결과를 검증할 수 있음
class QuizRewardIntegrationTest extends IntegrationTestSupport {

    private static final int READ_EXP = PointExperienceProvisionInformation.COMPLETE_READ_CONTENT_EXP;
    private static final int CORRECT_POINT = PointExperienceProvisionInformation.CORRECT_ANSWER_POINT;
    private static final int CORRECT_EXP = PointExperienceProvisionInformation.CORRECT_ANSWER_EXPERIENCE;
    private static final int WRONG_POINT = PointExperienceProvisionInformation.WRONG_ANSWER_POINT;
    private static final int WRONG_EXP = PointExperienceProvisionInformation.WRONG_ANSWER_EXPERIENCE;

    private static final int CORRECT_NO = 1;
    private static final int WRONG_NO = 2;

    private static final int DAILY_POINT = PointExperienceProvisionInformation.ATTENDANCE_ONE_DAY_POINT;
    private static final int DAILY_EXP = PointExperienceProvisionInformation.ATTENDANCE_ONE_DAY_EXP;

    @Autowired
    private QuizService quizService;

    @Autowired
    private ContentService contentService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ContentRepository contentRepository;

    @Autowired
    private ReadContentRepository readContentRepository;

    @Autowired
    private QuizRepository quizRepository;

    @Autowired
    private QuizChoiceRepository quizChoiceRepository;

    @Autowired
    private QuizSolveRepository quizSolveRepository;

    @Autowired
    private RewardHistoryRepository rewardHistoryRepository;

    @Autowired
    private MissionRepository missionRepository;

    @Autowired
    private AttendanceRepository attendanceRepository;

    private Long userId;
    private Long contentId;
    private Long quizId;

    @BeforeEach
    void setUp() {
        User user = userRepository.save(User.builder()
                .name("tester")
                .provider(OAuthProvider.KAKAO)
                .providerId("test-provider-id")
                .build());

        Content content = contentRepository.save(Content.builder()
                .title("테스트 글")
                .content("본문")
                .contentDate(LocalDateTime.now())
                .contentCategory(ContentCategory.ECONOMY)
                .contentLevel(ContentLevel.BEGINNER)
                .batchTime(LocalDateTime.now())
                .build());

        Quiz quiz = quizRepository.save(Quiz.builder()
                .quizNum(1)
                .content(content)
                .question("테스트 질문")
                .quizDiff(ContentLevel.BEGINNER)
                .quizCategory("ECONOMY")
                .build());

        quizChoiceRepository.save(QuizChoice.builder()
                .choiceNo(CORRECT_NO).choiceText("정답").isCorrect(true).quiz(quiz).build());
        quizChoiceRepository.save(QuizChoice.builder()
                .choiceNo(WRONG_NO).choiceText("오답").isCorrect(false).quiz(quiz).build());

        userId = user.getId();
        contentId = content.getContentId();
        quizId = quiz.getQuizId();

        // 실제 흐름처럼 글을 읽고(상세 진입) 퀴즈를 푼다
        contentService.getContentDetailWithCount(userId, contentId, false);
    }

    @AfterEach
    void tearDown() {
        // FK 순서대로 삭제
        rewardHistoryRepository.deleteAllInBatch();
        attendanceRepository.deleteAllInBatch();   // 유저를 참조하므로 유저보다 먼저
        quizSolveRepository.deleteAllInBatch();
        readContentRepository.deleteAllInBatch();
        quizChoiceRepository.deleteAllInBatch();
        quizRepository.deleteAllInBatch();
        missionRepository.deleteAllInBatch();
        contentRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
    }

    private QuizSubmitResponse submit(int selectedNo) {
        return quizService.submit(userId, new QuizSubmitRequest(quizId, selectedNo, null));
    }

    private long quizRewardCount() {
        return rewardHistoryRepository.findAll().stream()
                .filter(history -> history.getReason() == HistoryMessage.QUIZ_ANSWERS
                        || history.getReason() == HistoryMessage.QUIZ_CHALLENGE)
                .count();
    }

    @Test
    @DisplayName("글을 읽고 퀴즈를 맞히면 정답 보상과 오늘 출석 보상을 함께 받는다")
    void correctAnswer_reward() {
        // when
        QuizSubmitResponse response = submit(CORRECT_NO);

        // then
        assertThat(response.quizResultResponse().isAnswerCorrect()).isTrue();
        assertThat(response.reward().earnedPoint()).isEqualTo(CORRECT_POINT + DAILY_POINT);
        assertThat(response.reward().earnedExp()).isEqualTo(CORRECT_EXP + DAILY_EXP);
        assertThat(response.reward().isDailyAttendance()).isTrue();
        assertThat(response.reward().isWeeklyAttendance()).isFalse();

        User user = userRepository.findById(userId).orElseThrow();
        assertThat(user.getPoint()).isEqualTo(CORRECT_POINT + DAILY_POINT);
        assertThat(user.getExp()).isEqualTo(READ_EXP + CORRECT_EXP + DAILY_EXP);
        assertThat(rewardHistoryRepository.findAll())
                .extracting("reason")
                .containsExactlyInAnyOrder(
                        HistoryMessage.READ_THE_CONTENT,
                        HistoryMessage.QUIZ_ANSWERS,
                        HistoryMessage.ATTENDANCE_COMPLETED_TODAY);
        assertThat(attendanceRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("글을 읽고 퀴즈를 틀려도 도전 보상과 오늘 출석 보상을 함께 받는다")
    void wrongAnswer_reward() {
        QuizSubmitResponse response = submit(WRONG_NO);

        assertThat(response.quizResultResponse().isAnswerCorrect()).isFalse();
        assertThat(response.reward().earnedPoint()).isEqualTo(WRONG_POINT + DAILY_POINT);
        assertThat(response.reward().earnedExp()).isEqualTo(WRONG_EXP + DAILY_EXP);

        User user = userRepository.findById(userId).orElseThrow();
        assertThat(user.getPoint()).isEqualTo(WRONG_POINT + DAILY_POINT);
        assertThat(user.getExp()).isEqualTo(READ_EXP + WRONG_EXP + DAILY_EXP);
        assertThat(rewardHistoryRepository.findAll())
                .extracting("reason")
                .containsExactlyInAnyOrder(
                        HistoryMessage.READ_THE_CONTENT,
                        HistoryMessage.QUIZ_CHALLENGE,
                        HistoryMessage.ATTENDANCE_COMPLETED_TODAY);
    }

    @Test
    @DisplayName("같은 글의 퀴즈를 다시 제출하면 '이미 제출' 에러가 나고 보상은 한 번만 받는다")
    void submitTwice_conflictAndRewardOnce() {
        // given
        submit(CORRECT_NO);

        // when & then
        assertThatThrownBy(() -> submit(CORRECT_NO))
                .isInstanceOf(ConflictException.class);

        assertThat(quizRewardCount()).isEqualTo(1);
        assertThat(userRepository.findById(userId).orElseThrow().getPoint()).isEqualTo(CORRECT_POINT + DAILY_POINT);
        assertThat(attendanceRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("퀴즈 제출이 동시에 들어오면 하나만 성공하고, 늦은 요청은 '이미 제출' 에러로 끝나며 보상은 한 번만 받는다")
    void concurrentSubmit_oneSuccessAndConflict() throws Exception {
        // given
        int threadCount = 2;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<QuizSubmitResponse>> futures = new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {
            futures.add(executor.submit(() -> {
                ready.countDown();
                start.await();
                return submit(CORRECT_NO);
            }));
        }

        // when: 두 스레드가 준비되면 동시에 출발
        ready.await();
        start.countDown();

        int successCount = 0;
        List<Throwable> failures = new ArrayList<>();
        for (Future<QuizSubmitResponse> future : futures) {
            try {
                future.get(10, TimeUnit.SECONDS);
                successCount++;
            } catch (ExecutionException e) {
                failures.add(e.getCause());
            }
        }
        executor.shutdown();

        // then
        assertThat(successCount).isEqualTo(1);
        assertThat(failures).hasSize(1);
        assertThat(failures.get(0)).isInstanceOf(ConflictException.class);
        assertThat(quizRewardCount()).isEqualTo(1);
        assertThat(userRepository.findById(userId).orElseThrow().getPoint()).isEqualTo(CORRECT_POINT + DAILY_POINT);
        assertThat(attendanceRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("글을 다 읽지 않고 퀴즈만 풀면 출석으로 인정하지 않는다")
    void quizWithoutReading_noAttendance() {
        // given: 읽기 기록을 '읽는 중'(미완료) 상태로 만든다
        readContentRepository.deleteAllInBatch();
        rewardHistoryRepository.deleteAllInBatch();
        User user = userRepository.findById(userId).orElseThrow();
        Content content = contentRepository.findById(contentId).orElseThrow();
        readContentRepository.save(ReadContent.of(user, content));

        // when
        QuizSubmitResponse response = submit(CORRECT_NO);

        // then
        assertThat(response.reward().earnedPoint()).isEqualTo(CORRECT_POINT);
        assertThat(attendanceRepository.count()).isZero();
    }
}