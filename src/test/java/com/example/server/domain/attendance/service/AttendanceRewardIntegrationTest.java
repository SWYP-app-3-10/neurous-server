package com.example.server.domain.attendance.service;

import static org.assertj.core.api.Assertions.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import com.example.server.domain.reward.service.RewardService;
import com.example.server.domain.user.entity.vo.CharacterLevel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.example.server.domain.attendance.repository.AttendanceRepository;
import com.example.server.domain.auth.enums.OAuthProvider;
import com.example.server.domain.reward.entity.vo.HistoryMessage;
import com.example.server.domain.reward.repository.RewardHistoryRepository;
import com.example.server.domain.reward.service.command.PointExperienceProvisionInformation;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.support.IntegrationTestSupport;
import org.springframework.transaction.support.TransactionTemplate;

// 클래스에 @Transactional을 붙이지 않음: 서비스의 트랜잭션이 실제로 커밋돼야 결과를 검증할 수 있음
class AttendanceRewardIntegrationTest extends IntegrationTestSupport {

    private static final int DAILY_POINT = PointExperienceProvisionInformation.ATTENDANCE_ONE_DAY_POINT;
    private static final int DAILY_EXP = PointExperienceProvisionInformation.ATTENDANCE_ONE_DAY_EXP;
    private static final int WEEKLY_POINT = PointExperienceProvisionInformation.ATTENDANCE_ALL_WEEK_POINT;
    private static final int WEEKLY_EXP = PointExperienceProvisionInformation.ATTENDANCE_ALL_WEEK_EXP;

    @Autowired
    private RewardService rewardService;

    @Autowired
    private TransactionTemplate transactionTemplate;

    // 테스트 기준 주의 월요일 (checkInToday에 날짜를 직접 넘기므로 어느 주든 상관없음)
    private static final LocalDate WEEK_MONDAY = LocalDate.now()
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .minusWeeks(1);

    @Autowired
    private AttendanceService attendanceService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private RewardHistoryRepository rewardHistoryRepository;

    private Long userId;

    @BeforeEach
    void setUp() {
        User user = userRepository.save(User.builder()
                .name("tester")
                .provider(OAuthProvider.KAKAO)
                .providerId("test-provider-id")
                .build());
        userId = user.getId();
    }

    @AfterEach
    void tearDown() {
        // FK 순서대로 삭제
        rewardHistoryRepository.deleteAllInBatch();
        attendanceRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
    }

    private void attend(LocalDate date) {
        transactionTemplate.executeWithoutResult(status -> {
            User user = userRepository.findByIdForUpdate(userId).orElseThrow();
            rewardService.grant(user, attendanceService.checkInToday(user, date));
        });
    }

    private List<HistoryMessage> rewardReasons() {
        return rewardHistoryRepository.findAll().stream()
                .map(history -> history.getReason())
                .toList();
    }

    @Test
    @DisplayName("그날 처음 출석하면 일일 출석 보상을 받는다")
    void firstAttendance_reward() {
        // when
        attend(WEEK_MONDAY);

        // then
        User user = userRepository.findById(userId).orElseThrow();
        assertThat(user.getPoint()).isEqualTo(DAILY_POINT);
        assertThat(user.getExp()).isEqualTo(DAILY_EXP);
        assertThat(attendanceRepository.count()).isEqualTo(1);
        assertThat(rewardReasons()).containsExactly(HistoryMessage.ATTENDANCE_COMPLETED_TODAY);
    }

    @Test
    @DisplayName("같은 날 다시 출석해도 보상은 한 번만 받는다")
    void sameDay_twice_rewardOnce() {
        // when
        attend(WEEK_MONDAY);
        attend(WEEK_MONDAY);

        // then
        User user = userRepository.findById(userId).orElseThrow();
        assertThat(user.getPoint()).isEqualTo(DAILY_POINT);
        assertThat(attendanceRepository.count()).isEqualTo(1);
        assertThat(rewardHistoryRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("다음 날 출석하면 일일 출석 보상을 또 받는다")
    void nextDay_rewardAgain() {
        // when
        attend(WEEK_MONDAY);
        attend(WEEK_MONDAY.plusDays(1));

        // then
        User user = userRepository.findById(userId).orElseThrow();
        assertThat(user.getPoint()).isEqualTo(DAILY_POINT * 2);
        assertThat(attendanceRepository.count()).isEqualTo(2);
    }

    private void attendAllLastWeek() {
        for (int day = 0; day < 7; day++) {
            attend(WEEK_MONDAY.plusDays(day));
        }
    }

    @Test
    @DisplayName("월~일을 모두 출석하면 일요일 출석 때 주간 보너스를 바로 받는다")
    void allWeek_weeklyBonusOnSunday() {
        // given: 월~토 출석
        for (int day = 0; day < 6; day++) {
            attend(WEEK_MONDAY.plusDays(day));
        }
        assertThat(rewardReasons()).doesNotContain(HistoryMessage.ATTENDANCE_COMPLETED_THIS_WEEK);

        // when: 일요일 출석
        attend(WEEK_MONDAY.plusDays(6));

        // then
        User user = userRepository.findById(userId).orElseThrow();
        assertThat(user.getPoint()).isEqualTo(DAILY_POINT * 7 + WEEKLY_POINT);
        assertThat(user.getExp()).isEqualTo(DAILY_EXP * 7 + WEEKLY_EXP);
        assertThat(rewardReasons())
                .filteredOn(reason -> reason == HistoryMessage.ATTENDANCE_COMPLETED_THIS_WEEK)
                .hasSize(1);
    }

    @Test
    @DisplayName("일요일에 다시 출석해도 주간 보너스는 한 번만 받는다")
    void sundayTwice_weeklyBonusOnce() {
        // given
        for (int day = 0; day < 7; day++) {
            attend(WEEK_MONDAY.plusDays(day));
        }

        // when: 같은 일요일에 다시 학습
        attend(WEEK_MONDAY.plusDays(6));

        // then
        assertThat(rewardReasons())
                .filteredOn(reason -> reason == HistoryMessage.ATTENDANCE_COMPLETED_THIS_WEEK)
                .hasSize(1);
        assertThat(userRepository.findById(userId).orElseThrow().getPoint())
                .isEqualTo(DAILY_POINT * 7 + WEEKLY_POINT);
    }

    @Test
    @DisplayName("한 주에 하루라도 빠지면 주간 보너스를 받지 않는다")
    void missedDay_noWeeklyBonus() {
        // when: 수요일만 빠짐
        for (int day = 0; day < 7; day++) {
            if (day == 2) {
                continue;
            }
            attend(WEEK_MONDAY.plusDays(day));
        }

        // then
        User user = userRepository.findById(userId).orElseThrow();
        assertThat(user.getPoint()).isEqualTo(DAILY_POINT * 6);
        assertThat(rewardReasons()).doesNotContain(HistoryMessage.ATTENDANCE_COMPLETED_THIS_WEEK);
    }

    @Test
    @DisplayName("지난주 일요일부터 이번 주 토요일까지 7일 연속이어도 주가 걸치면 주간 보너스를 받지 않는다")
    void sevenDaysAcrossWeeks_noWeeklyBonus() {
        // when: 일요일 ~ 다음 주 토요일
        for (int day = -1; day < 6; day++) {
            attend(WEEK_MONDAY.plusDays(day));
        }

        // then
        assertThat(rewardReasons()).doesNotContain(HistoryMessage.ATTENDANCE_COMPLETED_THIS_WEEK);
    }

    @Test
    @DisplayName("주간 보너스로 다음 레벨 기준을 넘으면 레벨과 레벨업 표시가 갱신된다")
    void weeklyBonus_crossThreshold_levelUp() {
        // given: 일일 출석 7번까지는 LEVEL_1, 주간 보너스를 받으면 LEVEL_2가 되는 경험치
        User user = userRepository.findById(userId).orElseThrow();
        int startExp = CharacterLevel.LEVEL_2.getThreshold() - DAILY_EXP * 7 - WEEKLY_EXP;
        user.addPointAndExp(0, startExp);
        userRepository.save(user);

        // when
        for (int day = 0; day < 7; day++) {
            attend(WEEK_MONDAY.plusDays(day));
        }

        // then
        User result = userRepository.findById(userId).orElseThrow();
        assertThat(result.getExp()).isEqualTo(CharacterLevel.LEVEL_2.getThreshold());
        assertThat(result.getCharacterLevel()).isEqualTo(CharacterLevel.LEVEL_2);
        assertThat(result.isPendingModuleLevelUp()).isTrue();
    }
}