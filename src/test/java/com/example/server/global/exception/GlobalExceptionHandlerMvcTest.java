package com.example.server.global.exception;

import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.server.domain.auth.controller.AuthController;
import com.example.server.domain.auth.service.AuthService;
import com.example.server.domain.content.controller.ContentController;
import com.example.server.domain.content.service.ContentService;
import com.example.server.domain.user.controller.UserController;
import com.example.server.domain.user.service.UserService;
import com.example.server.global.security.principal.UserPrincipal;
import com.example.server.global.security.resolver.CurrentUserArgumentResolver;

class GlobalExceptionHandlerMvcTest {

    private MockMvc mockMvc;

    @RestController
    static class DeniedController {
        @GetMapping("/test/denied")
        public void denied() {
            throw new AccessDeniedException("denied");
        }
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new AuthController(mock(AuthService.class)),
                        new UserController(mock(UserService.class)),
                        new ContentController(mock(ContentService.class)),
                        new DeniedController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new CurrentUserArgumentResolver())
                .build();

        // @CurrentUserId 가 읽어갈 로그인 사용자
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(new UserPrincipal(1L, "test@test.com"), null, List.of()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("@Valid 검증 실패는 400과 어노테이션에 적은 메시지로 응답한다")
    void validationFailure_returns400() throws Exception {
        mockMvc.perform(patch("/api/user/update/level")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("NS1002"))
                .andExpect(jsonPath("$.message").value("난이도는 선택은 필수입니다."));
    }

    @Test
    @DisplayName("필수 요청 파라미터가 없으면 400으로 응답한다")
    void missingParameter_returns400() throws Exception {
        mockMvc.perform(post("/api/content/difficulty/change"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("NS1003"));
    }

    @Test
    @DisplayName("지원하지 않는 HTTP 메서드는 405와 Allow 헤더로 응답한다")
    void unsupportedMethod_returns405() throws Exception {
        mockMvc.perform(get("/api/auth/refresh"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", "POST"))
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.code").value("NS1007"));
    }

    @Test
    @DisplayName("지원하지 않는 Content-Type은 415로 응답한다")
    void unsupportedContentType_returns415() throws Exception {
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("{\"refreshToken\":\"x\"}"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("NS1008"));
    }

    @Test
    @DisplayName("권한이 거부되면 403으로 응답한다")
    void accessDenied_returns403() throws Exception {
        mockMvc.perform(get("/test/denied"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH1003"));
    }

    @Test
    @DisplayName("깨진 JSON은 기존처럼 400으로 응답한다")
    void malformedJson_returns400() throws Exception {
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{broken"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("NS1001"));
    }
}