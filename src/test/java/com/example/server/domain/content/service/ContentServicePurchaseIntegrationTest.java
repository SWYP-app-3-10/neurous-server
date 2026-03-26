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
import com.example.server.domain.reward.repository.RewardHistoryRepository;
import com.example.server.domain.reward.service.command.PointExperienceProvisionInformation;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.global.exception.model.BadRequestException;
import com.example.server.support.IntegrationTestSupport;

// 클래스에 @Transactional을 붙이지 않음: 서비스의 트랜잭션이 실제로 커밋돼야 결과를 검증할 수 있음
class ContentServicePurchaseIntegrationTest extends IntegrationTestSupport {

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

    private Long contentId;

    @BeforeEach
    void setUp() {
        Content content = contentRepository.save(Content.builder()
                .title("테스트 글")
                .content("본문")
                .contentDate(LocalDateTime.now())
                .contentCategory(ContentCategory.ECONOMY)
                .contentLevel(ContentLevel.BEGINNER)
                .batchTime(LocalDateTime.now())
                .build());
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

    private Long createUser(int point) {
        return userRepository.save(User.builder()
                .name("tester")
                .provider(OAuthProvider.KAKAO)
                .providerId("test-provider-id")
                .point(point)
                .build()).getId();
    }

    private int pointOf(Long userId) {
        return userRepository.findById(userId).orElseThrow().getPoint();
    }

    @Test
    @DisplayName("포인트가 충분하면 글 가격만큼 차감하고 해금한다")
    void enoughPoint_purchase() {
        // given
        Long userId = createUser(CONTENT_PRICE + 20);

        // when
        contentService.purchaseContentByPoint(userId, contentId);

        // then
        assertThat(pointOf(userId)).isEqualTo(20);
        assertThat(readContentRepository.existsByUser_IdAndContent_ContentId(userId, contentId)).isTrue();
        assertThat(userRepository.findById(userId).orElseThrow().getCountReadContent()).isZero();
    }

    @Test
    @DisplayName("포인트가 부족하면 포인트 부족 에러가 나고 포인트와 해금 기록은 그대로다")
    void notEnoughPoint_throwsException() {
        // given
        Long userId = createUser(CONTENT_PRICE - 10);

        // when & then
        assertThatThrownBy(() -> contentService.purchaseContentByPoint(userId, contentId))
                .isInstanceOf(BadRequestException.class);

        assertThat(pointOf(userId)).isEqualTo(CONTENT_PRICE - 10);
        assertThat(readContentRepository.count()).isZero();
    }

    @Test
    @DisplayName("이미 해금된 글을 다시 구매하면 에러 없이 끝나고 포인트는 다시 차감되지 않는다")
    void alreadyOwned_noCharge() {
        // given
        Long userId = createUser(CONTENT_PRICE * 2);
        contentService.purchaseContentByPoint(userId, contentId);

        // when
        contentService.purchaseContentByPoint(userId, contentId);

        // then
        assertThat(pointOf(userId)).isEqualTo(CONTENT_PRICE);
        assertThat(readContentRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("같은 글 구매가 동시에 들어와도 두 요청 모두 성공하고 포인트는 한 번만 차감된다")
    void concurrentPurchase_chargeOnce() throws Exception {
        // given
        Long userId = createUser(CONTENT_PRICE * 2);
        int threadCount = 2;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {
            futures.add(executor.submit(() -> {
                ready.countDown();
                start.await();
                contentService.purchaseContentByPoint(userId, contentId);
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
        assertThat(pointOf(userId)).isEqualTo(CONTENT_PRICE);
    }
}