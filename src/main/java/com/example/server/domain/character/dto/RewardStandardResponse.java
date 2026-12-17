package com.example.server.domain.character.dto;

import java.util.Arrays;
import java.util.List;

import com.example.server.domain.reward.metadata.entity.RewardInfoData;
import com.example.server.domain.reward.service.command.RewardType;

public record RewardStandardResponse(
        List<Description> descriptions,
        List<Reward> rewards
) {

    public static RewardStandardResponse of(List<RewardInfoData> infoData) {
        List<Description> descriptions = infoData.stream()
                .map(Description::from)
                .toList();

        List<Reward> rewards = Arrays.stream(RewardType.values())
                .map(Reward::from)
                .toList();

        return new RewardStandardResponse(descriptions, rewards);
    }

    // "경험치란?", "포인트란?" 같은 설명 (reward_info_data)
    public record Description(
            String rewardType,
            String description
    ) {
        public static Description from(RewardInfoData data) {
            return new Description(data.getRewardType(), data.getRewardDescription());
        }
    }

    // 실제 지급 기준 (RewardType = 지급 로직과 같은 값)
    public record Reward(
            RewardType type,
            String item,
            int point,
            int exp
    ) {
        public static Reward from(RewardType type) {
            return new Reward(type, type.getReason().getMessage(), type.getPoint(), type.getExp());
        }
    }
}