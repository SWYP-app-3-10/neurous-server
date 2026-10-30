package com.example.server.domain.user.entity;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.example.server.domain.auth.enums.OAuthProvider;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.support.IntegrationTestSupport;

class UserConcurrentUpdateIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private UserRepository userRepository;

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
        userRepository.deleteAllInBatch();
    }

    @Test
    @DisplayName("다른 트랜잭션이 포인트와 무관한 필드를 수정해도 그 사이 지급된 포인트는 사라지지 않는다")
    void otherFieldUpdate_doesNotOverwritePoint() {
        TransactionTemplate requestA = new TransactionTemplate(transactionManager);
        TransactionTemplate requestB = new TransactionTemplate(transactionManager);
        requestB.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        requestA.executeWithoutResult(statusA -> {
            // 요청 A: 유저를 먼저 불러옴 (이 시점 point = 0)
            User userInA = userRepository.findById(userId).orElseThrow();

            // 요청 B: 그 사이 보상을 지급하고 먼저 커밋 (point = 40)
            requestB.executeWithoutResult(statusB -> {
                User userInB = userRepository.findById(userId).orElseThrow();
                userInB.addPointAndExp(40, 0);
            });

            // 요청 A: 포인트와 무관한 필드만 바꾸고 커밋
            userInA.updateNotificationStatus(true);
        });

        User result = userRepository.findById(userId).orElseThrow();
        assertThat(result.getPoint()).isEqualTo(40);
        assertThat(result.isNotificationStatus()).isTrue();
    }
}