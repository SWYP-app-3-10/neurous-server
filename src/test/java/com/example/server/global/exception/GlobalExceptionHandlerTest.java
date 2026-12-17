package com.example.server.global.exception;

import static org.assertj.core.api.Assertions.*;

import java.sql.SQLIntegrityConstraintViolationException;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import com.example.server.global.exception.dto.ErrorResponse;
import com.example.server.global.exception.message.ErrorMessage;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/test");

    @Test
    @DisplayName("MySQL 중복 키 에러(1062)는 409로 응답한다")
    void duplicateKey_returns409() {
        // given
        SQLIntegrityConstraintViolationException cause =
                new SQLIntegrityConstraintViolationException("Duplicate entry", "23000", 1062);
        DataIntegrityViolationException e = new DataIntegrityViolationException("duplicate", cause);

        // when
        ResponseEntity<ErrorResponse> response = handler.handleDataIntegrityViolation(e, request);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().code()).isEqualTo(ErrorMessage.NS_DUPLICATE_REQUEST.getCode());
    }

    @Test
    @DisplayName("중복 키가 아닌 무결성 에러(NOT NULL 위반 등)는 500으로 응답한다")
    void otherViolation_returns500() {
        // given: MySQL 1048 = Column cannot be null
        SQLIntegrityConstraintViolationException cause =
                new SQLIntegrityConstraintViolationException("Column cannot be null", "23000", 1048);
        DataIntegrityViolationException e = new DataIntegrityViolationException("not null", cause);

        // when
        ResponseEntity<ErrorResponse> response = handler.handleDataIntegrityViolation(e, request);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().code()).isEqualTo(ErrorMessage.INTERNAL_SERVER_ERROR.getCode());
    }
}