package com.example.server.domain.reward.service;

import static org.assertj.core.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.example.server.domain.auth.enums.OAuthProvider;
import com.example.server.domain.reward.repository.RewardHistoryRepository;
import com.example.server.domain.reward.service.command.RewardType;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.support.IntegrationTestSupport;

class RewardServiceIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private RewardService rewardService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RewardHistoryRepository rewardHistoryRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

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
        rewardHistoryRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
    }

    @Test
    @DisplayName("트랜잭션 밖에서 보상을 지급하면 예외가 난다")
    void grant_withoutTransaction_throwsException() {
        User user = userRepository.findById(userId).orElseThrow();

        assertThatThrownBy(() -> rewardService.grant(user, List.of(RewardType.WATCH_AD)))
                .isInstanceOf(IllegalTransactionStateException.class);
        assertThat(rewardHistoryRepository.count()).isZero();
    }

    @Test
    @DisplayName("트랜잭션 안에서 락을 잡고 지급하면 포인트와 이력이 DB에 저장된다")
    void grant_withTransaction_persisted() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            User user = userRepository.findByIdForUpdate(userId).orElseThrow();
            rewardService.grant(user, List.of(RewardType.WATCH_AD));
        });

        assertThat(userRepository.findById(userId).orElseThrow().getPoint())
                .isEqualTo(RewardType.WATCH_AD.getPoint());
        assertThat(rewardHistoryRepository.count()).isEqualTo(1);
    }
}