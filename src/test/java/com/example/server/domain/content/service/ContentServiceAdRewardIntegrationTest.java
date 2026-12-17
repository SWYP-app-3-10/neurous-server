package com.example.server.domain.content.service;

import static org.assertj.core.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import com.example.server.domain.reward.service.command.PointExperienceProvisionInformation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.example.server.domain.auth.enums.OAuthProvider;
import com.example.server.domain.content.entity.Content;
import com.example.server.domain.content.entity.vo.ContentCategory;
import com.example.server.domain.content.entity.vo.ContentLevel;
import com.example.server.domain.content.repository.ContentRepository;
import com.example.server.domain.content.repository.ReadContentRepository;
import com.example.server.domain.reward.repository.RewardHistoryRepository;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.support.IntegrationTestSupport;

// 클래스에 @Transactional을 붙이지 않음: 서비스의 트랜잭션이 실제로 커밋돼야 스레드끼리 결과가 보임
class ContentServiceAdRewardIntegrationTest extends IntegrationTestSupport {

    private static final int REMAINING_POINT =
            PointExperienceProvisionInformation.WATCH_AD_REWARDS_POINT
                    - PointExperienceProvisionInformation.NEED_READ_CONTENT_POINT;

    @Autowired
    private ContentService contentService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ContentRepository contentRepository;

    @Autowired
    private ReadContentRepository readContentRepository;

    @Autowired
    private RewardHistoryRepository rewardHistoryRepository;

    private Long userId;
    private Long contentId;

    @BeforeEach
    void setUp() {
        User user = userRepository.save(User.builder()
                .name("tester")
                .provider(OAuthProvider.KAKAO)
                .providerId("test-provider-id")
                .build());

        Content content = contentRepository.save(Content.builder()
                .title("테스트 글")
                .content("본문")
                .contentDate(LocalDateTime.now())
                .contentCategory(ContentCategory.ECONOMY)
                .contentLevel(ContentLevel.BEGINNER)
                .batchTime(LocalDateTime.now())
                .build());

        userId = user.getId();
        contentId = content.getContentId();
    }

    @AfterEach
    void tearDown() {
        // FK 순서대로 삭제
        rewardHistoryRepository.deleteAllInBatch();
        readContentRepository.deleteAllInBatch();
        contentRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
    }

    @Test
    @DisplayName("안 읽은 글로 광고 해금하면 광고 포인트 지급 후 열람 포인트가 차감되고 해금된다")
    void watchAd_newContent_rewardAndUnlock() {
        // when
        contentService.watchAdAndRewardUnLockContent(userId, contentId);

        // then
        assertThat(userRepository.findById(userId).orElseThrow().getPoint()).isEqualTo(REMAINING_POINT);
        assertThat(rewardHistoryRepository.count()).isEqualTo(1);
        assertThat(readContentRepository.existsByUser_IdAndContent_ContentId(userId, contentId)).isTrue();
    }

    @Test
    @DisplayName("같은 글로 광고 해금을 두 번 호출해도 보상은 한 번만 지급된다")
    void watchAd_calledTwice_rewardOnce() {
        // when
        contentService.watchAdAndRewardUnLockContent(userId, contentId);
        contentService.watchAdAndRewardUnLockContent(userId, contentId);

        // then
        assertThat(userRepository.findById(userId).orElseThrow().getPoint()).isEqualTo(REMAINING_POINT);
        assertThat(rewardHistoryRepository.count()).isEqualTo(1);
        assertThat(readContentRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("같은 글로 광고 해금이 동시에 들어와도 해금과 보상은 한 번만 처리된다")
    void watchAd_concurrentRequests_rewardOnce() throws Exception {
        // given
        int threadCount = 2;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {
            futures.add(executor.submit(() -> {
                ready.countDown();
                start.await();
                contentService.watchAdAndRewardUnLockContent(userId, contentId);
                return null;
            }));
        }

        // when: 두 스레드가 준비되면 동시에 출발
        ready.await();
        start.countDown();
        for (Future<?> future : futures) {
            future.get(10, TimeUnit.SECONDS);
        }
        executor.shutdown();

        // then
        assertThat(readContentRepository.count()).isEqualTo(1);
        assertThat(rewardHistoryRepository.count()).isEqualTo(1);
        assertThat(userRepository.findById(userId).orElseThrow().getPoint()).isEqualTo(REMAINING_POINT);
    }
}