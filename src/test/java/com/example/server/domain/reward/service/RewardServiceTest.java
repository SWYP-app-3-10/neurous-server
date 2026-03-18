package com.example.server.domain.reward.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.server.domain.reward.dto.response.RewardResultResponse;
import com.example.server.domain.reward.entity.RewardHistory;
import com.example.server.domain.reward.repository.RewardHistoryRepository;
import com.example.server.domain.reward.service.command.RewardType;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.entity.vo.CharacterLevel;
import com.example.server.global.storage.StorageConfig;

@ExtendWith(MockitoExtension.class)
class RewardServiceTest {

    @InjectMocks
    private RewardService rewardService;

    @Mock
    private RewardHistoryRepository rewardHistoryRepository;

    @Mock
    private StorageConfig storageConfig;

    @Test
    @DisplayName("보상 한 건을 지급하면 지급액과 지급 후 잔액을 돌려주고, 레벨업이 없으면 levelUp은 null이다")
    void grant_single_noLevelUp() {
        // given
        User user = User.builder().point(100).exp(0).build();

        // when
        RewardResultResponse result = rewardService.grant(user, List.of(RewardType.WATCH_AD));

        // then
        assertThat(result.earnedPoint()).isEqualTo(RewardType.WATCH_AD.getPoint());
        assertThat(result.earnedExp()).isEqualTo(RewardType.WATCH_AD.getExp());
        assertThat(result.totalPoint()).isEqualTo(100 + RewardType.WATCH_AD.getPoint());
        assertThat(result.currentLevel()).isEqualTo(CharacterLevel.LEVEL_1);
        assertThat(result.levelUp()).isNull();
        then(rewardHistoryRepository).should().save(any(RewardHistory.class));
    }

    @Test
    @DisplayName("여러 건을 한 번에 지급하면 합계를 돌려주고 이력은 건수만큼 저장된다")
    void grant_multiple_sumAndHistoryPerItem() {
        // given
        User user = User.builder().point(0).exp(0).build();
        List<RewardType> rewards = List.of(RewardType.ATTENDANCE_TODAY, RewardType.ATTENDANCE_WEEK);

        // when
        RewardResultResponse result = rewardService.grant(user, rewards);

        // then
        int expectedPoint = RewardType.ATTENDANCE_TODAY.getPoint() + RewardType.ATTENDANCE_WEEK.getPoint();
        int expectedExp = RewardType.ATTENDANCE_TODAY.getExp() + RewardType.ATTENDANCE_WEEK.getExp();

        assertThat(result.earnedPoint()).isEqualTo(expectedPoint);
        assertThat(result.earnedExp()).isEqualTo(expectedExp);
        assertThat(result.totalPoint()).isEqualTo(expectedPoint);
        assertThat(result.totalExp()).isEqualTo(expectedExp);
        assertThat(result.details()).hasSize(2);
        then(rewardHistoryRepository).should(times(2)).save(any(RewardHistory.class));
    }

    @Test
    @DisplayName("경험치가 다음 레벨 기준을 넘으면 levelUp에 이전/새 레벨과 캐릭터 정보가 담긴다")
    void grant_crossThreshold_levelUp() {
        // given: 다음 레벨까지 글 읽기 보상 1번만큼 남은 상태
        int startExp = CharacterLevel.LEVEL_2.getThreshold() - RewardType.READ_CONTENT.getExp();
        User user = User.builder().exp(startExp).build();
        given(storageConfig.getProfileUrl(anyString())).willReturn("profile-url");
        given(storageConfig.getCharacterUrl(anyString())).willReturn("character-url");

        // when
        RewardResultResponse result = rewardService.grant(user, List.of(RewardType.READ_CONTENT));

        // then
        assertThat(result.currentLevel()).isEqualTo(CharacterLevel.LEVEL_2);
        assertThat(result.levelUp()).isNotNull();
        assertThat(result.levelUp().previousLevel()).isEqualTo(CharacterLevel.LEVEL_1);
        assertThat(result.levelUp().newLevel()).isEqualTo(CharacterLevel.LEVEL_2);
        assertThat(result.levelUp().characterName()).isEqualTo(CharacterLevel.LEVEL_2.getCharacterName());
        assertThat(result.levelUp().profileUrl()).isEqualTo("profile-url");
        assertThat(result.levelUp().characterVideoUrl()).isEqualTo("character-url");
    }

    @Test
    @DisplayName("저장된 레벨이 경험치보다 뒤처져 있어도 이번 지급이 기준선을 넘지 않았으면 levelUp은 null이다")
    void grant_staleLevel_noLevelUpForThisRequest() {
        // given: 경험치는 LEVEL_2인데 레벨 컬럼은 LEVEL_1로 남아 있는 유저 (주간 출석 벌크 UPDATE 등)
        User user = User.builder()
                .exp(CharacterLevel.LEVEL_2.getThreshold() + 20)
                .characterLevel(CharacterLevel.LEVEL_1)
                .build();

        // when
        RewardResultResponse result = rewardService.grant(user, List.of(RewardType.READ_CONTENT));

        // then
        assertThat(result.levelUp()).isNull();
        assertThat(result.currentLevel()).isEqualTo(CharacterLevel.LEVEL_2);
        assertThat(user.isPendingModuleLevelUp()).isTrue();
    }
}