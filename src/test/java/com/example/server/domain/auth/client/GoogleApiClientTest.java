package com.example.server.domain.auth.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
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

class GoogleApiClientTest {

    private static final String USER_INFO_URL = "https://www.googleapis.com/oauth2/v2/userinfo";
    private static final String REVOKE_URL = "https://oauth2.googleapis.com/revoke";

    private MockRestServiceServer googleServer;
    private GoogleApiClient googleApiClient;

    @BeforeEach
    void setUp() {
        RestTemplate restTemplate = new RestTemplate();
        googleServer = MockRestServiceServer.bindTo(restTemplate).build();   // 구글 서버 대신 가짜 응답

        googleApiClient = new GoogleApiClient(restTemplate, new OAuthProperties());   // URL은 기본값 사용
    }

    private void assertThrows(Runnable call, ErrorMessage expected) {
        assertThatThrownBy(call::run)
                .isInstanceOfSatisfying(NeurousException.class,
                        e -> assertThat(e.getErrorMessage()).isEqualTo(expected));
    }

    @Test
    @DisplayName("구글이 토큰을 거부(401)하면 401 OAUTH2_INVALID_TOKEN 예외를 던진다")
    void googleRejectsToken_throwsInvalidToken() {
        googleServer.expect(requestTo(USER_INFO_URL)).andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThrows(() -> googleApiClient.getUserInfo("expired-token"), ErrorMessage.OAUTH2_INVALID_TOKEN);
    }

    @Test
    @DisplayName("구글 서버 장애(5xx)면 502 OAUTH2_GOOGLE_API_ERROR 예외를 던진다")
    void googleServerError_throwsApiError() {
        googleServer.expect(requestTo(USER_INFO_URL)).andRespond(withServerError());

        assertThrows(() -> googleApiClient.getUserInfo("token"), ErrorMessage.OAUTH2_GOOGLE_API_ERROR);
    }

    @Test
    @DisplayName("구글에 연결하지 못하면 502 OAUTH2_GOOGLE_API_ERROR 예외를 던진다")
    void googleUnreachable_throwsApiError() {
        googleServer.expect(requestTo(USER_INFO_URL)).andRespond(request -> {
            throw new IOException("connect timed out");
        });

        assertThrows(() -> googleApiClient.getUserInfo("token"), ErrorMessage.OAUTH2_GOOGLE_API_ERROR);
    }

    @Test
    @DisplayName("구글 응답 바디가 비어 있으면 502 OAUTH2_GOOGLE_API_ERROR 예외를 던진다")
    void emptyBody_throwsApiError() {
        googleServer.expect(requestTo(USER_INFO_URL)).andRespond(withSuccess());

        assertThrows(() -> googleApiClient.getUserInfo("token"), ErrorMessage.OAUTH2_GOOGLE_API_ERROR);
    }

    @Test
    @DisplayName("정상 응답이면 사용자 정보를 돌려준다")
    void success_returnsUserInfo() {
        googleServer.expect(requestTo(USER_INFO_URL))
                .andRespond(withSuccess("{\"id\":\"google-123\",\"email\":\"a@b.c\"}", MediaType.APPLICATION_JSON));

        assertThat(googleApiClient.getUserInfo("token").getProviderId()).isEqualTo("google-123");
    }

    @Test
    @DisplayName("연결 해제 시 구글이 토큰을 거부(400)하면 401 OAUTH2_INVALID_TOKEN 예외를 던진다")
    void unlinkRejectedToken_throwsInvalidToken() {
        googleServer.expect(requestTo(REVOKE_URL))
                .andRespond(withBadRequest().contentType(MediaType.APPLICATION_JSON).body("{\"error\":\"invalid_token\"}"));

        assertThrows(() -> googleApiClient.unlink("revoked-token"), ErrorMessage.OAUTH2_INVALID_TOKEN);
    }

    @Test
    @DisplayName("연결 해제 시 구글 서버 장애면 502 OAUTH2_GOOGLE_API_ERROR 예외를 던진다")
    void unlinkServerError_throwsApiError() {
        googleServer.expect(requestTo(REVOKE_URL)).andRespond(withServerError());

        assertThrows(() -> googleApiClient.unlink("token"), ErrorMessage.OAUTH2_GOOGLE_API_ERROR);
    }
}