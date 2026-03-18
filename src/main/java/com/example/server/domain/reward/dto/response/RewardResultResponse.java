package com.example.server.domain.reward.dto.response;

import java.util.List;

import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.entity.vo.CharacterLevel;

public record RewardResultResponse(
        int earnedPoint,
        int earnedExp,
        List<RewardDetail> details,
        int totalPoint,
        int totalExp,
        CharacterLevel currentLevel,
        LevelUpResult levelUp          // 레벨업 없으면 null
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
                levelUp
        );
    }
}