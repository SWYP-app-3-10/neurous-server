package com.example.server.domain.mission;

import static org.assertj.core.api.Assertions.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;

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
import com.example.server.domain.content.service.ContentService;
import com.example.server.domain.mission.entity.Mission;
import com.example.server.domain.mission.entity.vo.MissionType;
import com.example.server.domain.mission.repository.MissionRepository;
import com.example.server.domain.quiz.dto.request.QuizSubmitRequest;
import com.example.server.domain.quiz.dto.response.QuizSubmitResponse;
import com.example.server.domain.quiz.entity.Quiz;
import com.example.server.domain.quiz.entity.QuizChoice;
import com.example.server.domain.quiz.repository.QuizChoiceRepository;
import com.example.server.domain.quiz.repository.QuizRepository;
import com.example.server.domain.quiz.repository.QuizSolveRepository;
import com.example.server.domain.quiz.service.QuizService;
import com.example.server.domain.reward.dto.response.RewardDetail;
import com.example.server.domain.reward.entity.vo.HistoryMessage;
import com.example.server.domain.reward.repository.RewardHistoryRepository;
import com.example.server.domain.reward.service.command.RewardType;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.support.IntegrationTestSupport;

// 클래스에 @Transactional을 붙이지 않음: 서비스의 트랜잭션이 실제로 커밋돼야 결과를 검증할 수 있음
class MissionRewardIntegrationTest extends IntegrationTestSupport {

    private static final int CORRECT_NO = 1;

    @Autowired private ContentService contentService;
    @Autowired private QuizService quizService;
    @Autowired private UserRepository userRepository;
    @Autowired private ContentRepository contentRepository;
    @Autowired private ReadContentRepository readContentRepository;
    @Autowired private QuizRepository quizRepository;
    @Autowired private QuizChoiceRepository quizChoiceRepository;
    @Autowired private QuizSolveRepository quizSolveRepository;
    @Autowired private MissionRepository missionRepository;
    @Autowired private AttendanceRepository attendanceRepository;
    @Autowired private RewardHistoryRepository rewardHistoryRepository;

    private User user;
    private Long contentId;
    private Long quizId;

    @BeforeEach
    void setUp() {
        user = userRepository.save(User.builder()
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

        contentId = content.getContentId();
        quizId = quiz.getQuizId();
    }

    @AfterEach
    void tearDown() {
        // FK 순서대로 삭제
        rewardHistoryRepository.deleteAllInBatch();
        attendanceRepository.deleteAllInBatch();
        quizSolveRepository.deleteAllInBatch();
        readContentRepository.deleteAllInBatch();
        quizChoiceRepository.deleteAllInBatch();
        quizRepository.deleteAllInBatch();
        missionRepository.deleteAllInBatch();
        contentRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
    }

    /** 오늘 미션을 만든다. completedCount개까지는 완료 상태 */
    private void createTodayMissions(int completedCount) {
        LocalDate today = LocalDate.now();
        Arrays.stream(MissionType.values()).forEach(type -> {
            boolean completed = type.getSequence() <= completedCount;
            missionRepository.save(Mission.builder()
                    .user(user)
                    .missionType(type)
                    .targetGoal(type.getDefaultGoalCount())
                    .currentProgress(completed ? type.getDefaultGoalCount() : 0)
                    .isCompleted(completed)
                    .lastResetDate(today)
                    .build());
        });
    }

    private Mission findMission(MissionType type) {
        return missionRepository.findAll().stream()
                .filter(mission -> mission.getMissionType() == type)
                .findFirst()
                .orElseThrow();
    }

    @Test
    @DisplayName("글을 처음 다 읽어 열려 있던 읽기 미션을 완료하면 미션 보상을 함께 받는다")
    void read_completesMission_reward() {
        // given
        createTodayMissions(0);

        // when
        ContentDetailResponse response = contentService.getContentDetailWithCount(user.getId(), contentId, false);

        // then
        assertThat(response.reward().details())
                .extracting(RewardDetail::type)
                .containsExactly(HistoryMessage.READ_THE_CONTENT, HistoryMessage.MISSION_ACCOMPLISHED_TODAY);
        assertThat(response.reward().earnedPoint()).isEqualTo(RewardType.MISSION.getPoint());
        assertThat(findMission(MissionType.FIRST_READ).isCompleted()).isTrue();
    }

    @Test
    @DisplayName("이미 읽은 글에 다시 들어가면 미션이 진행되지 않는다")
    void reread_noMissionProgress() {
        // given
        createTodayMissions(0);
        contentService.getContentDetailWithCount(user.getId(), contentId, false);

        // when
        ContentDetailResponse response = contentService.getContentDetailWithCount(user.getId(), contentId, false);

        // then
        assertThat(response.reward()).isNull();
        assertThat(findMission(MissionType.SECOND_READ).getCurrentProgress()).isZero();
    }

    @Test
    @DisplayName("마지막 미션을 완료하면 개별 미션 보상과 전체 완료 보너스를 함께 받는다")
    void lastMission_allCompletedBonus() {
        // given: 1~4번 미션 완료, 마지막(퀴즈 정답) 미션만 열려 있음
        createTodayMissions(MissionType.values().length - 1);
        contentService.getContentDetailWithCount(user.getId(), contentId, false);

        // when
        QuizSubmitResponse response = quizService.submit(user.getId(), new QuizSubmitRequest(quizId, CORRECT_NO, null));

        // then
        assertThat(response.reward().details())
                .extracting(RewardDetail::type)
                .contains(HistoryMessage.MISSION_ACCOMPLISHED_TODAY, HistoryMessage.MISSION_ALL_ACCOMPLISHED_TODAY);
        assertThat(missionRepository.findAll()).allMatch(Mission::isCompleted);
        assertThat(response.reward().isMissionCompleted()).isTrue();
        assertThat(response.reward().isAllMissionCompleted()).isTrue();
    }

    @Test
    @DisplayName("미션을 모두 완료한 뒤에는 미션 보상이 더 나오지 않는다")
    void allCompleted_noMoreMissionReward() {
        // given
        createTodayMissions(MissionType.values().length);

        // when
        ContentDetailResponse response = contentService.getContentDetailWithCount(user.getId(), contentId, false);

        // then
        assertThat(response.reward().details())
                .extracting(RewardDetail::type)
                .containsExactly(HistoryMessage.READ_THE_CONTENT);
    }
}