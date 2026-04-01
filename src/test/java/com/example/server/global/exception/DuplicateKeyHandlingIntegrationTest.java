package com.example.server.global.exception;

import static org.assertj.core.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;

import com.example.server.domain.auth.enums.OAuthProvider;
import com.example.server.domain.content.entity.Content;
import com.example.server.domain.content.entity.ReadContent;
import com.example.server.domain.content.entity.vo.ContentCategory;
import com.example.server.domain.content.entity.vo.ContentLevel;
import com.example.server.domain.content.repository.ContentRepository;
import com.example.server.domain.content.repository.ReadContentRepository;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.global.exception.dto.ErrorResponse;
import com.example.server.global.exception.message.ErrorMessage;
import com.example.server.support.IntegrationTestSupport;

/**
 * 실제 DB 가 던지는 무결성 에러를 GlobalExceptionHandler 에 넣어 응답을 확인한다.
 * MySQL 의 중복 키 에러 코드는 1062, H2 는 23505 라서 H2 에서는 409 테스트가 실패한다.
 */
@Disabled("측정용, 수동 실행")
class DuplicateKeyHandlingIntegrationTest extends IntegrationTestSupport {

    @Autowired private GlobalExceptionHandler handler;
    @Autowired private ReadContentRepository readContentRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private ContentRepository contentRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/content/1");

    @AfterEach
    void tearDown() {
        for (String table : List.of("read_content", "content", "users")) {
            jdbcTemplate.update("DELETE FROM " + table);
        }
    }

    @Test
    @DisplayName("실제 DB 의 중복 키 에러는 409 NS1011 로 응답한다")
    void realDuplicateKey_returns409() {
        // given: 같은 유저, 같은 글의 읽기 기록을 한 번 저장해 둔다
        User user = createUser();
        Content content = createContent();
        readContentRepository.saveAndFlush(ReadContent.of(user, content));

        // when: 같은 읽기 기록을 한 번 더 저장해 DB 가 던지는 진짜 예외를 받는다
        DataIntegrityViolationException e = catchThrowableOfType(
                () -> readContentRepository.saveAndFlush(ReadContent.of(user, content)),
                DataIntegrityViolationException.class);
        ResponseEntity<ErrorResponse> response = handler.handleDataIntegrityViolation(e, request);

        // then
        assertThat(e).as("DB 가 던진 예외").isNotNull();
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().code()).isEqualTo(ErrorMessage.NS_DUPLICATE_REQUEST.getCode());
    }

    @Test
    @DisplayName("실제 DB 의 외래 키 위반은 중복 키가 아니므로 500 으로 응답한다")
    void realForeignKeyViolation_returns500() {
        // given
        Content content = createContent();

        // when: 존재하지 않는 유저로 읽기 기록을 넣어 외래 키 위반을 일으킨다
        DataIntegrityViolationException e = catchThrowableOfType(
                () -> jdbcTemplate.update(
                        "INSERT INTO read_content (user_id, content_id, read_at, is_completed, deleted) VALUES (?, ?, ?, 0, 0)",
                        999_999L, content.getContentId(), LocalDateTime.now()),
                DataIntegrityViolationException.class);
        ResponseEntity<ErrorResponse> response = handler.handleDataIntegrityViolation(e, request);

        // then
        assertThat(e).as("DB 가 던진 예외").isNotNull();
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().code()).isEqualTo(ErrorMessage.INTERNAL_SERVER_ERROR.getCode());
    }

    private User createUser() {
        return userRepository.save(User.builder()
                .name("tester")
                .provider(OAuthProvider.KAKAO)
                .providerId("dup-" + System.nanoTime())
                .build());
    }

    private Content createContent() {
        return contentRepository.save(Content.builder()
                .title("title")
                .content("body")
                .contentDate(LocalDateTime.now())
                .contentCategory(ContentCategory.values()[0])
                .contentLevel(ContentLevel.values()[0])
                .batchTime(LocalDateTime.now())
                .build());
    }
}