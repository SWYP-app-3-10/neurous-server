package com.example.server.domain.reward.dto.response;

import java.util.List;

import com.example.server.domain.reward.entity.vo.HistoryMessage;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.entity.vo.CharacterLevel;
import com.fasterxml.jackson.annotation.JsonProperty;

import io.swagger.v3.oas.annotations.media.Schema;

public record RewardResultResponse(
        @Schema(description = "이번 요청으로 받은 포인트 합계")
        int earnedPoint,

        @Schema(description = "이번 요청으로 받은 경험치 합계")
        int earnedExp,

        @Schema(description = "이번 요청으로 받은 보상 항목별 내역 (배지 표시용)")
        List<RewardDetail> details,

        @Schema(description = "지급 후 보유 포인트")
        int totalPoint,

        @Schema(description = "지급 후 보유 경험치")
        int totalExp,

        @Schema(description = "지급 후 현재 레벨")
        CharacterLevel currentLevel,

        @JsonProperty("isLevelUp")
        @Schema(description = "이번 요청으로 레벨업했는지")
        boolean isLevelUp,

        @Schema(description = "레벨업 정보 (레벨업이 없으면 null)", nullable = true)
        LevelUpResult levelUp,

        @JsonProperty("isMissionCompleted")
        @Schema(description = "이번 요청으로 미션을 하나 완료했는지")
        boolean isMissionCompleted,

        @JsonProperty("isAllMissionCompleted")
        @Schema(description = "이번 요청으로 오늘 미션을 모두 완료했는지")
        boolean isAllMissionCompleted,

        @JsonProperty("isDailyAttendance")
        @Schema(description = "이번 요청으로 오늘 출석이 처리됐는지")
        boolean isDailyAttendance,

        @JsonProperty("isWeeklyAttendance")
        @Schema(description = "이번 요청으로 이번 주(월~일) 출석을 모두 채웠는지")
        boolean isWeeklyAttendance
) {
    public static RewardResultResponse of(List<RewardDetail> details, User user, LevelUpResult levelUp) {
        int earnedPoint = details.stream().mapToInt(RewardDetail::point).sum();
        int earnedExp = details.stream().mapToInt(RewardDetail::exp).sum();

        return new RewardResultResponse(
                earnedPoint,
                earnedExp,
                details,
                user.getPoint(),
                user.getExp(),
                user.getCharacterLevel(),
                levelUp != null,
                levelUp,
                contains(details, HistoryMessage.MISSION_ACCOMPLISHED_TODAY),
                contains(details, HistoryMessage.MISSION_ALL_ACCOMPLISHED_TODAY),
                contains(details, HistoryMessage.ATTENDANCE_COMPLETED_TODAY),
                contains(details, HistoryMessage.ATTENDANCE_COMPLETED_THIS_WEEK)
        );
    }

    private static boolean contains(List<RewardDetail> details, HistoryMessage type) {
        return details.stream().anyMatch(detail -> detail.type() == type);
    }
}