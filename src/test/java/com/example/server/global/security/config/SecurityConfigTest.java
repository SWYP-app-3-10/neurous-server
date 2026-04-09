package com.example.server.global.security.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.server.domain.user.service.DifficultyLevelService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityConfigTest {


    // 보안 통과 여부만 보기 위해 서비스는 가짜로 대체 (테스트 DB에는 레벨 데이터가 없음)
    @MockitoBean
    private DifficultyLevelService difficultyLevelService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void 토큰_없이_보호된_API를_호출하면_헤더와_바디_모두_401() throws Exception {
        mockMvc.perform(get("/api/mypage"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("AUTH1008"));
    }

    @Test
    void 공개_API는_토큰_없이_조회할_수_있다() throws Exception {
        mockMvc.perform(get("/api/levels/BEGINNER"))
                .andExpect(status().isOk());
    }

    @Test
    void 공개_API라도_GET이_아닌_요청은_인증이_필요하다() throws Exception {
        mockMvc.perform(post("/api/levels/BEGINNER"))
                .andExpect(status().isUnauthorized());
    }
}