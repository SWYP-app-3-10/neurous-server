package com.example.server.domain.reward.dto.response;

import static org.assertj.core.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.example.server.domain.reward.service.command.RewardType;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.entity.vo.CharacterLevel;

class RewardResultResponseTest {

    private RewardResultResponse resultOf(LevelUpResult levelUp, RewardType... types) {
        List<RewardDetail> details = java.util.Arrays.stream(types)
                .map(RewardDetail::from)
                .toList();
        return RewardResultResponse.of(details, User.builder().build(), levelUp);
    }

    @Test
    @DisplayName("퀴즈 보상만 받으면 출석·미션·레벨업 여부는 모두 false다")
    void onlyQuiz_allFlagsFalse() {
        RewardResultResponse result = resultOf(null, RewardType.QUIZ_CORRECT);

        assertThat(result.isLevelUp()).isFalse();
        assertThat(result.isMissionCompleted()).isFalse();
        assertThat(result.isAllMissionCompleted()).isFalse();
        assertThat(result.isDailyAttendance()).isFalse();
        assertThat(result.isWeeklyAttendance()).isFalse();
    }

    @Test
    @DisplayName("받은 보상 종류에 맞춰 출석·미션 여부가 true가 되고 경험치는 합산된다")
    void allRewards_flagsTrueAndExpSummed() {
        RewardResultResponse result = resultOf(null,
                RewardType.QUIZ_CORRECT,
                RewardType.ATTENDANCE_TODAY,
                RewardType.ATTENDANCE_WEEK,
                RewardType.MISSION,
                RewardType.MISSION_ALL);

        assertThat(result.isDailyAttendance()).isTrue();
        assertThat(result.isWeeklyAttendance()).isTrue();
        assertThat(result.isMissionCompleted()).isTrue();
        assertThat(result.isAllMissionCompleted()).isTrue();
        assertThat(result.earnedExp()).isEqualTo(
                RewardType.QUIZ_CORRECT.getExp()
                        + RewardType.ATTENDANCE_TODAY.getExp()
                        + RewardType.ATTENDANCE_WEEK.getExp()
                        + RewardType.MISSION.getExp()
                        + RewardType.MISSION_ALL.getExp());
    }

    @Test
    @DisplayName("레벨업 정보가 있으면 isLevelUp이 true다")
    void levelUp_isLevelUpTrue() {
        LevelUpResult levelUp = LevelUpResult.of(CharacterLevel.LEVEL_1, CharacterLevel.LEVEL_2, "profile", "video");

        RewardResultResponse result = resultOf(levelUp, RewardType.READ_CONTENT);

        assertThat(result.isLevelUp()).isTrue();
        assertThat(result.levelUp().newLevel()).isEqualTo(CharacterLevel.LEVEL_2);
    }
}