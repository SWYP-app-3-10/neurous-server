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
import com.example.server.domain.mission.repository.MissionRepository;
import com.example.server.domain.reward.entity.vo.HistoryMessage;
import com.example.server.domain.reward.repository.RewardHistoryRepository;
import com.example.server.domain.reward.service.command.PointExperienceProvisionInformation;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.support.IntegrationTestSupport;

// 클래스에 @Transactional을 붙이지 않음: 서비스의 트랜잭션이 실제로 커밋돼야 결과를 검증할 수 있음
class ContentServiceReadRewardIntegrationTest extends IntegrationTestSupport {

    private static final int READ_EXP = PointExperienceProvisionInformation.COMPLETE_READ_CONTENT_EXP;
    private static final int CONTENT_PRICE = PointExperienceProvisionInformation.NEED_READ_CONTENT_POINT;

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

    @Autowired
    private MissionRepository missionRepository;

    private Long userId;
    private Long contentId;

    @BeforeEach
    void setUp() {
        User user = userRepository.save(User.builder()
                .name("tester")
                .provider(OAuthProvider.KAKAO)
                .providerId("test-provider-id")
                .point(CONTENT_PRICE)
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
        missionRepository.deleteAllInBatch();
        contentRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
    }

    @Test
    @DisplayName("무료로 처음 읽는 글이면 상세 진입 시 읽기 보상을 받고 무료 횟수가 1 차감된다")
    void freeRead_firstEntry_reward() {
        // when
        contentService.getContentDetailWithCount(userId, contentId, false);

        // then
        User user = userRepository.findById(userId).orElseThrow();
        assertThat(user.getExp()).isEqualTo(READ_EXP);
        assertThat(user.getCountReadContent()).isEqualTo(1);
        assertThat(rewardHistoryRepository.findAll())
                .extracting("reason")
                .containsExactly(HistoryMessage.READ_THE_CONTENT);
        assertThat(readContentRepository.findByUser_IdAndContent_ContentId(userId, contentId).orElseThrow()
                .isCompleted()).isTrue();
    }

    @Test
    @DisplayName("이미 읽은 글에 다시 들어가면 읽기 보상을 다시 받지 않고 무료 횟수도 차감되지 않는다")
    void freeRead_reEntry_noReward() {
        // when
        contentService.getContentDetailWithCount(userId, contentId, false);
        contentService.getContentDetailWithCount(userId, contentId, false);

        // then
        User user = userRepository.findById(userId).orElseThrow();
        assertThat(user.getExp()).isEqualTo(READ_EXP);
        assertThat(user.getCountReadContent()).isEqualTo(1);
        assertThat(rewardHistoryRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("포인트로 구매한 글도 상세 진입 시 읽기 보상을 받는다")
    void purchasedContent_entry_reward() {
        // given
        contentService.purchaseContentByPoint(userId, contentId);

        // when
        contentService.getContentDetailWithCount(userId, contentId, false);

        // then
        User user = userRepository.findById(userId).orElseThrow();
        assertThat(user.getExp()).isEqualTo(READ_EXP);
        assertThat(rewardHistoryRepository.findAll())
                .extracting("reason")
                .contains(HistoryMessage.READ_THE_CONTENT);
        assertThat(readContentRepository.findByUser_IdAndContent_ContentId(userId, contentId).orElseThrow()
                .isCompleted()).isTrue();
    }

    @Test
    @DisplayName("포인트로 구매한 글은 상세 진입 시 무료 횟수를 차감하지 않는다")
    void purchasedContent_entry_noFreeCount() {
        // given
        contentService.purchaseContentByPoint(userId, contentId);

        // when
        contentService.getContentDetailWithCount(userId, contentId, false);

        // then
        User user = userRepository.findById(userId).orElseThrow();
        assertThat(user.getCountReadContent()).isZero();
        assertThat(user.getPoint()).isZero();
    }

    @Test
    @DisplayName("같은 글 상세 진입이 동시에 들어와도 두 요청 모두 성공하고 읽기 보상은 한 번만 지급된다")
    void firstEntry_concurrentRequests_rewardOnce() throws Exception {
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
                contentService.getContentDetailWithCount(userId, contentId, false);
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
        assertThat(userRepository.findById(userId).orElseThrow().getExp()).isEqualTo(READ_EXP);
    }
}