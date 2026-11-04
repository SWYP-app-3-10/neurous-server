package com.example.server.global.security.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.example.server.domain.auth.service.AuthService;
import com.example.server.global.security.jwt.JwtProperties;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityConfigTest {

    @MockitoBean
    private RedisTemplate<String, String> redisTemplate;

    // 토큰 갱신 API가 실제 DB 조회 없이 통과 여부만 보이도록 가짜로 대체
    @MockitoBean
    private AuthService authService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtProperties jwtProperties;

    private String token(String secret, Date expiresAt) {
        return Jwts.builder()
                .setSubject("1")
                .claim("email", "test@test.com")
                .setIssuedAt(new Date())
                .setExpiration(expiresAt)
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    private String expiredToken() {
        return token(jwtProperties.getSecret(), new Date(System.currentTimeMillis() - 60_000));
    }

    @Test
    @DisplayName("토큰 없이 보호된 API를 호출하면 401 AUTH1008")
    void noToken_returns401() throws Exception {
        mockMvc.perform(get("/api/mypage"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code").value("AUTH1008"));
    }

    @Test
    @DisplayName("만료된 토큰이면 401 AUTH1002 (앱은 토큰 갱신)")
    void expiredToken_returnsExpired() throws Exception {
        mockMvc.perform(get("/api/mypage").header("Authorization", "Bearer " + expiredToken()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH1002"));
    }

    @Test
    @DisplayName("다른 키로 서명된 토큰이면 401 AUTH1001 (앱은 재로그인)")
    void forgedToken_returnsInvalid() throws Exception {
        String forged = token("another-secret-key-with-enough-length-for-hmac-32",
                new Date(System.currentTimeMillis() + 600_000));

        mockMvc.perform(get("/api/mypage").header("Authorization", "Bearer " + forged))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH1001"));
    }

    @Test
    @DisplayName("형식이 깨진 토큰이면 401 AUTH1001")
    void malformedToken_returnsInvalid() throws Exception {
        mockMvc.perform(get("/api/mypage").header("Authorization", "Bearer abc"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH1001"));
    }

    @Test
    @DisplayName("공개 API는 만료된 토큰이 붙어 있어도 통과한다")
    void publicApiWithExpiredToken_passes() throws Exception {
        mockMvc.perform(post("/api/auth/refresh")
                        .header("Authorization", "Bearer " + expiredToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"x\"}"))
                .andExpect(status().isOk());
    }
}