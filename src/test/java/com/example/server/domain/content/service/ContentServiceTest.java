package com.example.server.domain.content.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.util.List;
import java.util.Optional;

import com.example.server.domain.reward.service.command.PointExperienceProvisionInformation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.server.domain.content.dto.response.PurchaseResultResponse;
import com.example.server.domain.content.entity.Content;
import com.example.server.domain.content.entity.ReadContent;
import com.example.server.domain.content.repository.ContentRepository;
import com.example.server.domain.content.repository.ReadContentRepository;
import com.example.server.domain.content.service.command.PurchaseStatus;
import com.example.server.domain.reward.service.RewardService;
import com.example.server.domain.reward.service.command.RewardType;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class ContentServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long CONTENT_ID = 10L;
    private static final int AD_POINT = PointExperienceProvisionInformation.WATCH_AD_REWARDS_POINT;
    private static final int CONTENT_PRICE = PointExperienceProvisionInformation.NEED_READ_CONTENT_POINT;

    @InjectMocks
    private ContentService contentService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ContentRepository contentRepository;

    @Mock
    private ReadContentRepository readContentRepository;

    @Mock
    private RewardService rewardService;

    @Test
    @DisplayName("이미 해금된 글이면 광고 보상을 지급하지 않는다")
    void watchAd_alreadyUnlocked_noReward() {
        // given
        User user = User.builder().id(USER_ID).point(0).build();
        given(userRepository.findByIdForUpdate(USER_ID)).willReturn(Optional.of(user));
        given(readContentRepository.existsByUser_IdAndContent_ContentId(USER_ID, CONTENT_ID)).willReturn(true);

        // when
        PurchaseResultResponse result = contentService.watchAdAndRewardUnLockContent(USER_ID, CONTENT_ID);

        // then
        assertThat(result.purchaseStatus()).isEqualTo(PurchaseStatus.ALREADY_OWNED);
        assertThat(user.getPoint()).isZero();
        then(rewardService).should(never()).grant(any(), any());
        then(readContentRepository).should(never()).save(any());
    }

    @Test
    @DisplayName("안 읽은 글이면 광고 포인트를 지급하고 열람 포인트를 차감해 해금한다")
    void watchAd_notUnlocked_rewardAndUnlock() {
        // given
        User user = User.builder().id(USER_ID).point(0).build();
        Content content = Content.builder().contentId(CONTENT_ID).build();
        given(userRepository.findByIdForUpdate(USER_ID)).willReturn(Optional.of(user));
        given(contentRepository.findById(CONTENT_ID)).willReturn(Optional.of(content));
        given(readContentRepository.existsByUser_IdAndContent_ContentId(USER_ID, CONTENT_ID)).willReturn(false);
        // 실제 RewardService처럼 광고 보상 포인트를 유저에게 더해줌
        given(rewardService.grant(user, List.of(RewardType.WATCH_AD))).willAnswer(invocation -> {
            user.addPointAndExp(RewardType.WATCH_AD.getPoint(), RewardType.WATCH_AD.getExp());
            return null;
        });

        // when
        PurchaseResultResponse result = contentService.watchAdAndRewardUnLockContent(USER_ID, CONTENT_ID);

        // then
        assertThat(user.getPoint()).isEqualTo(AD_POINT - CONTENT_PRICE);
        assertThat(result.purchaseStatus()).isEqualTo(PurchaseStatus.PURCHASED);
        assertThat(result.usedPoint()).isEqualTo(CONTENT_PRICE);
        assertThat(result.totalPoint()).isEqualTo(AD_POINT - CONTENT_PRICE);
        then(rewardService).should().grant(user, List.of(RewardType.WATCH_AD));
        then(readContentRepository).should().save(any(ReadContent.class));
    }
}