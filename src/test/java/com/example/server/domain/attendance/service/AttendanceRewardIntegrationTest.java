package com.example.server.domain.attendance.service;

import static org.assertj.core.api.Assertions.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.example.server.domain.attendance.repository.AttendanceRepository;
import com.example.server.domain.attendance.scheduler.AttendanceScheduler;
import com.example.server.domain.auth.enums.OAuthProvider;
import com.example.server.domain.content.service.ContentService;
import com.example.server.domain.reward.entity.vo.HistoryMessage;
import com.example.server.domain.reward.repository.RewardHistoryRepository;
import com.example.server.domain.reward.service.command.PointExperienceProvisionInformation;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.entity.vo.CharacterLevel;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.support.IntegrationTestSupport;

// 클래스에 @Transactional을 붙이지 않음: 서비스의 트랜잭션이 실제로 커밋돼야 결과를 검증할 수 있음
class AttendanceRewardIntegrationTest extends IntegrationTestSupport {

    private static final int DAILY_POINT = PointExperienceProvisionInformation.ATTENDANCE_ONE_DAY_POINT;
    private static final int DAILY_EXP = PointExperienceProvisionInformation.ATTENDANCE_ONE_DAY_EXP;
    private static final int WEEKLY_POINT = PointExperienceProvisionInformation.ATTENDANCE_ALL_WEEK_POINT;
    private static final int WEEKLY_EXP = PointExperienceProvisionInformation.ATTENDANCE_ALL_WEEK_EXP;

    // 지난주 월요일 (배치는 월요일 0시에 지난주 월~일 출석을 확인함)
    private static final LocalDate LAST_MONDAY = LocalDate.now()
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .minusWeeks(1);

    @Autowired
    private AttendanceService attendanceService;

    @Autowired
    private AttendanceScheduler attendanceScheduler;

    @Autowired
    private ContentService contentService;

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
        attendanceService.providedAttendanceRewardToday(date.atTime(9, 0), userId);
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
        attend(LAST_MONDAY);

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
        attend(LAST_MONDAY);
        attend(LAST_MONDAY);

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
        attend(LAST_MONDAY);
        attend(LAST_MONDAY.plusDays(1));

        // then
        User user = userRepository.findById(userId).orElseThrow();
        assertThat(user.getPoint()).isEqualTo(DAILY_POINT * 2);
        assertThat(attendanceRepository.count()).isEqualTo(2);
    }

    private void attendAllLastWeek() {
        for (int day = 0; day < 7; day++) {
            attend(LAST_MONDAY.plusDays(day));
        }
    }

    @Test
    @DisplayName("지난주 월~일 모두 출석했으면 월요일 배치에서 주간 보너스를 받는다")
    void allWeek_weeklyBonusByBatch() {
        // given
        attendAllLastWeek();

        // when
        attendanceScheduler.checkAttendanceForOneWeekAndResetAttendanceCount();

        // then
        User user = userRepository.findById(userId).orElseThrow();
        assertThat(user.getPoint()).isEqualTo(DAILY_POINT * 7 + WEEKLY_POINT);
        assertThat(user.getExp()).isEqualTo(DAILY_EXP * 7 + WEEKLY_EXP);
        assertThat(rewardReasons())
                .filteredOn(reason -> reason == HistoryMessage.ATTENDANCE_COMPLETED_THIS_WEEK)
                .hasSize(1);
    }

    @Test
    @DisplayName("배치가 두 번 실행돼도 주간 보너스는 한 번만 받는다")
    void batchTwice_weeklyBonusOnce() {
        // given
        attendAllLastWeek();

        // when
        attendanceScheduler.checkAttendanceForOneWeekAndResetAttendanceCount();
        attendanceScheduler.checkAttendanceForOneWeekAndResetAttendanceCount();

        // then
        assertThat(rewardReasons())
                .filteredOn(reason -> reason == HistoryMessage.ATTENDANCE_COMPLETED_THIS_WEEK)
                .hasSize(1);
        assertThat(userRepository.findById(userId).orElseThrow().getPoint())
                .isEqualTo(DAILY_POINT * 7 + WEEKLY_POINT);
    }

    @Test
    @DisplayName("주간 보너스로 다음 레벨 기준을 넘으면 레벨과 레벨업 표시가 갱신된다")
    void weeklyBonus_crossThreshold_levelUp() {
        // given: 일일 출석 7번까지는 LEVEL_1, 주간 보너스를 받으면 LEVEL_2가 되는 경험치
        User user = userRepository.findById(userId).orElseThrow();
        int startExp = CharacterLevel.LEVEL_2.getThreshold() - DAILY_EXP * 7 - WEEKLY_EXP;
        user.addPointAndExp(0, startExp);
        userRepository.save(user);
        attendAllLastWeek();

        // when
        attendanceScheduler.checkAttendanceForOneWeekAndResetAttendanceCount();

        // then
        User result = userRepository.findById(userId).orElseThrow();
        assertThat(result.getExp()).isEqualTo(CharacterLevel.LEVEL_2.getThreshold());
        assertThat(result.getCharacterLevel()).isEqualTo(CharacterLevel.LEVEL_2);
        assertThat(result.isPendingModuleLevelUp()).isTrue();
    }

    @Test
    @DisplayName("지난주에 하루라도 빠졌으면 배치에서 주간 보너스를 받지 않는다")
    void missedDay_noWeeklyBonus() {
        // when: 수요일만 빠짐
        for (int day = 0; day < 7; day++) {
            if (day == 2) {
                continue;
            }
            attend(LAST_MONDAY.plusDays(day));
        }
        attendanceScheduler.checkAttendanceForOneWeekAndResetAttendanceCount();

        // then
        User user = userRepository.findById(userId).orElseThrow();
        assertThat(user.getPoint()).isEqualTo(DAILY_POINT * 6);
        assertThat(rewardReasons()).doesNotContain(HistoryMessage.ATTENDANCE_COMPLETED_THIS_WEEK);
    }

    @Test
    @DisplayName("탐색 화면 첫 조회가 동시에 들어와도 두 요청 모두 성공하고 출석 보상은 한 번만 지급된다")
    void explore_concurrentFirstVisit_rewardOnce() throws Exception {
        // given
        int threadCount = 2;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {
            futures.add(executor.submit(() -> {
                ready.countDown();
                start.await();
                contentService.getExplore(userId, 0, 10);
                return null;
            }));
        }

        // when: 두 스레드가 준비되면 동시에 출발
        ready.await();
        start.countDown();
        for (Future<?> future : futures) {
            future.get(10, TimeUnit.SECONDS);
        }
        executor.shutdown();

        // then
        assertThat(attendanceRepository.count()).isEqualTo(1);
        assertThat(rewardHistoryRepository.count()).isEqualTo(1);
        assertThat(userRepository.findById(userId).orElseThrow().getPoint()).isEqualTo(DAILY_POINT);
    }
}