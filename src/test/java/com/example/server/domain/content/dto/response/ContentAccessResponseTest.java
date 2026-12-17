package com.example.server.domain.content.dto.response;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.example.server.domain.reward.service.command.PointExperienceProvisionInformation;

class ContentAccessResponseTest {

    @Test
    @DisplayName("광고 팝업 문구의 포인트는 실제 광고 보상 포인트와 같다")
    void adMessage_matchesRewardPoint() {
        int rewardPoint = PointExperienceProvisionInformation.WATCH_AD_REWARDS_POINT;

        ContentAccessResponse response = ContentAccessResponse.ofUseAd(0, 30, 30, rewardPoint);

        assertThat(response.getMessage()).contains(rewardPoint + "포인트");
    }

    @Test
    @DisplayName("포인트 사용 팝업 문구의 포인트는 실제 차감 포인트와 같다")
    void pointMessage_matchesRequiredPoint() {
        int requiredPoint = PointExperienceProvisionInformation.NEED_READ_CONTENT_POINT;

        ContentAccessResponse response = ContentAccessResponse.ofUsePoint(50, requiredPoint);

        assertThat(response.getMessage()).contains(requiredPoint + "포인트");
    }
}