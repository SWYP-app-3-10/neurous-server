package com.example.server.global.exception;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.server.global.exception.message.ErrorMessage;
import com.example.server.global.exception.model.BadRequestException;
import com.example.server.global.exception.model.ConflictException;
import com.example.server.global.exception.model.ForbiddenException;
import com.example.server.global.exception.model.NotFoundException;
import com.example.server.global.exception.model.UnauthorizedException;

class NeurousExceptionHandlingTest {

    private MockMvc mockMvc;

    @RestController
    static class ThrowingController {
        @GetMapping("/test/bad-request")
        public void badRequest() { throw new BadRequestException(ErrorMessage.USER_INVALID_INTEREST_COUNT); }

        @GetMapping("/test/unauthorized")
        public void unauthorized() { throw new UnauthorizedException(ErrorMessage.INVALID_TOKEN); }

        @GetMapping("/test/forbidden")
        public void forbidden() { throw new ForbiddenException(ErrorMessage.ACCESS_DENIED); }

        @GetMapping("/test/not-found")
        public void notFound() { throw new NotFoundException(ErrorMessage.USER_NOT_FOUND); }

        @GetMapping("/test/conflict")
        public void conflict() { throw new ConflictException(ErrorMessage.QUIZ_ALREADY_SOLVED); }

        // 예외 종류와 ErrorMessage 의 상태가 다른 실수
        @GetMapping("/test/mismatch")
        public void mismatch() { throw new BadRequestException(ErrorMessage.USER_NOT_FOUND); }
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ThrowingController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("각 예외는 ErrorMessage에 정의된 상태와 코드로 응답한다")
    void eachException_usesErrorMessageStatus() throws Exception {
        mockMvc.perform(get("/test/bad-request")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400)).andExpect(jsonPath("$.code").value("USER3002"));
        mockMvc.perform(get("/test/unauthorized")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401)).andExpect(jsonPath("$.code").value("AUTH1001"));
        mockMvc.perform(get("/test/forbidden")).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403)).andExpect(jsonPath("$.code").value("AUTH1003"));
        mockMvc.perform(get("/test/not-found")).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404)).andExpect(jsonPath("$.code").value("USER3001"));
        mockMvc.perform(get("/test/conflict")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409)).andExpect(jsonPath("$.code").value("QUIZ5007"));
    }

    @Test
    @DisplayName("예외 종류와 ErrorMessage 상태가 달라도 헤더와 바디가 어긋나지 않는다")
    void mismatchedExceptionType_headerAndBodyStayConsistent() throws Exception {
        mockMvc.perform(get("/test/mismatch"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}