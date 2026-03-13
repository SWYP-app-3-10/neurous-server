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

class GlobalExceptionHandlerTest {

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
    void 검증_실패는_400과_어노테이션_메시지() throws Exception {
        mockMvc.perform(patch("/api/user/update/level")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("NS1002"))
                .andExpect(jsonPath("$.message").value("난이도는 선택은 필수입니다."));
    }

    @Test
    void 필수_파라미터_누락은_400() throws Exception {
        mockMvc.perform(post("/api/content/difficulty/change"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("NS1003"));
    }

    @Test
    void 지원하지_않는_메서드는_405와_Allow_헤더() throws Exception {
        mockMvc.perform(get("/api/auth/refresh"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().string("Allow", "POST"))
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.code").value("NS1007"));
    }

    @Test
    void 지원하지_않는_ContentType은_415() throws Exception {
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("{\"refreshToken\":\"x\"}"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("NS1008"));
    }

    @Test
    void 권한_거부는_403() throws Exception {
        mockMvc.perform(get("/test/denied"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH1003"));
    }

    @Test
    void 깨진_JSON은_기존대로_400() throws Exception {
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{broken"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("NS1001"));
    }
}