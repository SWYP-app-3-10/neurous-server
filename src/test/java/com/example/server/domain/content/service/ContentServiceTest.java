package com.example.server.domain.content.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.server.domain.content.entity.Content;
import com.example.server.domain.content.entity.ReadContent;
import com.example.server.domain.content.repository.ContentRepository;
import com.example.server.domain.content.repository.ReadContentRepository;
import com.example.server.domain.reward.entity.RewardHistory;
import com.example.server.domain.reward.entity.vo.HistoryMessage;
import com.example.server.domain.reward.repository.RewardHistoryRepository;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class ContentServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long CONTENT_ID = 10L;

    @InjectMocks
    private ContentService contentService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ContentRepository contentRepository;

    @Mock
    private ReadContentRepository readContentRepository;

    @Mock
    private RewardHistoryRepository rewardHistoryRepository;

    @Test
    @DisplayName("이미 해금된 글이면 광고 보상을 지급하지 않는다")
    void watchAd_alreadyUnlocked_noReward() {
        // given
        User user = User.builder().id(USER_ID).point(0).build();
        given(userRepository.findByIdForUpdate(USER_ID)).willReturn(Optional.of(user));
        given(readContentRepository.existsByUser_IdAndContent_ContentId(USER_ID, CONTENT_ID)).willReturn(true);

        // when
        contentService.watchAdAndRewardUnLockContent(USER_ID, CONTENT_ID);

        // then
        assertThat(user.getPoint()).isZero();
        then(rewardHistoryRepository).should(never()).save(any());
        then(readContentRepository).should(never()).save(any());
    }

    @Test
    @DisplayName("안 읽은 글이면 40포인트를 지급하고 30포인트를 차감해 해금한다")
    void watchAd_notUnlocked_rewardAndUnlock() {
        // given
        User user = User.builder().id(USER_ID).point(0).build();
        Content content = Content.builder().contentId(CONTENT_ID).build();
        given(userRepository.findByIdForUpdate(USER_ID)).willReturn(Optional.of(user));
        given(userRepository.findById(USER_ID)).willReturn(Optional.of(user));
        given(contentRepository.findById(CONTENT_ID)).willReturn(Optional.of(content));
        given(readContentRepository.existsByUser_IdAndContent_ContentId(USER_ID, CONTENT_ID)).willReturn(false);

        // when
        contentService.watchAdAndRewardUnLockContent(USER_ID, CONTENT_ID);

        // then
        assertThat(user.getPoint()).isEqualTo(10);
        then(rewardHistoryRepository).should().save(argThat((RewardHistory history) ->
                history.getReason() == HistoryMessage.WATCH_ADS_COMPLETED && history.getPoint() == 40));
        then(readContentRepository).should().save(any(ReadContent.class));
    }
}