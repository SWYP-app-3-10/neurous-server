package com.example.server.domain.auth.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import com.example.server.global.exception.message.ErrorMessage;
import com.example.server.global.exception.model.NeurousException;
import com.example.server.global.security.oauth.OAuthProperties;

class NaverApiClientTest {

    private static final String USER_INFO_URL = "https://openapi.naver.com/v1/nid/me";
    private static final String TOKEN_URL = "https://nid.naver.com/oauth2.0/token";   // 연결 해제(토큰 삭제)도 이 주소 사용

    private MockRestServiceServer naverServer;
    private NaverApiClient naverApiClient;

    @BeforeEach
    void setUp() {
        RestTemplate restTemplate = new RestTemplate();
        naverServer = MockRestServiceServer.bindTo(restTemplate).build();   // 네이버 서버 대신 가짜 응답

        naverApiClient = new NaverApiClient(restTemplate, new OAuthProperties());   // URL은 기본값 사용
    }

    private void assertThrows(Runnable call, ErrorMessage expected) {
        assertThatThrownBy(call::run)
                .isInstanceOfSatisfying(NeurousException.class,
                        e -> assertThat(e.getErrorMessage()).isEqualTo(expected));
    }

    @Test
    @DisplayName("네이버가 토큰을 거부(401)하면 401 OAUTH2_INVALID_TOKEN 예외를 던진다")
    void naverRejectsToken_throwsInvalidToken() {
        naverServer.expect(requestTo(USER_INFO_URL))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"resultcode\":\"024\",\"message\":\"Authentication failed\"}"));

        assertThrows(() -> naverApiClient.getUserInfo("expired-token"), ErrorMessage.OAUTH2_INVALID_TOKEN);
    }

    @Test
    @DisplayName("네이버 서버 장애(5xx)면 502 OAUTH2_NAVER_API_ERROR 예외를 던진다")
    void naverServerError_throwsApiError() {
        naverServer.expect(requestTo(USER_INFO_URL)).andRespond(withServerError());

        assertThrows(() -> naverApiClient.getUserInfo("token"), ErrorMessage.OAUTH2_NAVER_API_ERROR);
    }

    @Test
    @DisplayName("네이버에 연결하지 못하면 502 OAUTH2_NAVER_API_ERROR 예외를 던진다")
    void naverUnreachable_throwsApiError() {
        naverServer.expect(requestTo(USER_INFO_URL)).andRespond(request -> {
            throw new IOException("connect timed out");
        });

        assertThrows(() -> naverApiClient.getUserInfo("token"), ErrorMessage.OAUTH2_NAVER_API_ERROR);
    }

    @Test
    @DisplayName("HTTP 200이지만 resultcode가 00이 아니면 502 OAUTH2_NAVER_API_ERROR 예외를 던진다")
    void resultCodeNotSuccess_throwsApiError() {
        naverServer.expect(requestTo(USER_INFO_URL))
                .andRespond(withSuccess("{\"resultcode\":\"500\",\"message\":\"Internal Server Error\"}",
                        MediaType.APPLICATION_JSON));

        assertThrows(() -> naverApiClient.getUserInfo("token"), ErrorMessage.OAUTH2_NAVER_API_ERROR);
    }

    @Test
    @DisplayName("정상 응답이면 사용자 정보를 돌려준다")
    void success_returnsUserInfo() {
        naverServer.expect(requestTo(USER_INFO_URL))
                .andRespond(withSuccess("{\"resultcode\":\"00\",\"message\":\"success\","
                                + "\"response\":{\"id\":\"naver-123\",\"email\":\"a@b.c\",\"name\":\"홍길동\"}}",
                        MediaType.APPLICATION_JSON));

        assertThat(naverApiClient.getUserInfo("token").getProviderId()).isEqualTo("naver-123");
    }

    @Test
    @DisplayName("연결 해제 시 네이버가 토큰을 거부(401)하면 401 OAUTH2_INVALID_TOKEN 예외를 던진다")
    void unlinkRejectedToken_throwsInvalidToken() {
        naverServer.expect(requestTo(startsWith(TOKEN_URL))).andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThrows(() -> naverApiClient.unlink("expired-token"), ErrorMessage.OAUTH2_INVALID_TOKEN);
    }

    @Test
    @DisplayName("연결 해제 시 네이버 서버 장애면 502 OAUTH2_NAVER_API_ERROR 예외를 던진다")
    void unlinkServerError_throwsApiError() {
        naverServer.expect(requestTo(startsWith(TOKEN_URL))).andRespond(withServerError());

        assertThrows(() -> naverApiClient.unlink("token"), ErrorMessage.OAUTH2_NAVER_API_ERROR);
    }
}