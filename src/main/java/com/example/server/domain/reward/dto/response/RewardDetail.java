package com.example.server.domain.reward.dto.response;

import com.example.server.domain.reward.entity.vo.HistoryMessage;
import com.example.server.domain.reward.service.command.RewardType;

public record RewardDetail(
        HistoryMessage type,
        String message,
        int point,
        int exp
) {
    public static RewardDetail from(RewardType rewardType) {
        return new RewardDetail(
                rewardType.getReason(),
                rewardType.getReason().getMessage(),
                rewardType.getPoint(),
                rewardType.getExp()
        );
    }
}