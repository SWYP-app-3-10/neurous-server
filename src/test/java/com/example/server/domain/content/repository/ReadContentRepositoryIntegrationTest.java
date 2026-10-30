package com.example.server.domain.content.repository;

import static org.assertj.core.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import com.example.server.domain.auth.enums.OAuthProvider;
import com.example.server.domain.content.entity.Content;
import com.example.server.domain.content.entity.ReadContent;
import com.example.server.domain.content.entity.vo.ContentCategory;
import com.example.server.domain.content.entity.vo.ContentLevel;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.support.IntegrationTestSupport;

class ReadContentRepositoryIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private ReadContentRepository readContentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ContentRepository contentRepository;

    private User user;
    private Content content;

    @BeforeEach
    void setUp() {
        user = userRepository.save(User.builder()
                .name("tester")
                .provider(OAuthProvider.KAKAO)
                .providerId("test-provider-id")
                .build());

        content = contentRepository.save(Content.builder()
                .title("테스트 글")
                .content("본문")
                .contentDate(LocalDateTime.now())
                .contentCategory(ContentCategory.ECONOMY)
                .contentLevel(ContentLevel.BEGINNER)
                .batchTime(LocalDateTime.now())
                .build());
    }

    @AfterEach
    void tearDown() {
        readContentRepository.deleteAllInBatch();
        contentRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
    }

    @Test
    @DisplayName("같은 유저가 같은 글의 읽기 기록을 두 번 저장할 수 없다")
    void duplicateReadContent_throwsException() {
        readContentRepository.save(ReadContent.of(user, content));

        assertThatThrownBy(() -> readContentRepository.save(ReadContent.of(user, content)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("다른 글이면 같은 유저도 읽기 기록을 저장할 수 있다")
    void differentContent_saved() {
        Content otherContent = contentRepository.save(Content.builder()
                .title("다른 글")
                .content("본문")
                .contentDate(LocalDateTime.now())
                .contentCategory(ContentCategory.ECONOMY)
                .contentLevel(ContentLevel.BEGINNER)
                .batchTime(LocalDateTime.now())
                .build());

        readContentRepository.save(ReadContent.of(user, content));
        readContentRepository.save(ReadContent.of(user, otherContent));

        assertThat(readContentRepository.count()).isEqualTo(2);
    }
}