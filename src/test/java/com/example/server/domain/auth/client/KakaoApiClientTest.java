package com.example.server.domain.auth.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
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

class KakaoApiClientTest {

    private static final String USER_INFO_URL = "https://kapi.kakao.com/v2/user/me";

    private MockRestServiceServer kakaoServer;
    private KakaoApiClient kakaoApiClient;

    @BeforeEach
    void setUp() {
        RestTemplate restTemplate = new RestTemplate();
        kakaoServer = MockRestServiceServer.bindTo(restTemplate).build();   // 카카오 서버 대신 가짜 응답

        OAuthProperties oAuthProperties = mock(OAuthProperties.class, RETURNS_DEEP_STUBS);
        when(oAuthProperties.getKakao().getUserInfoUrl()).thenReturn(USER_INFO_URL);

        kakaoApiClient = new KakaoApiClient(restTemplate, oAuthProperties);
    }

    @Test
    @DisplayName("카카오가 토큰을 거부(401)하면 401 OAUTH2_INVALID_TOKEN 예외를 던진다")
    void kakaoRejectsToken_throwsInvalidToken() {
        kakaoServer.expect(requestTo(USER_INFO_URL))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED).contentType(MediaType.APPLICATION_JSON)
                        .body("{\"msg\":\"this access token does not exist\",\"code\":-401}"));

        assertThatThrownBy(() -> kakaoApiClient.getUserInfo("expired-token"))
                .isInstanceOfSatisfying(NeurousException.class,
                        e -> assertThat(e.getErrorMessage()).isEqualTo(ErrorMessage.OAUTH2_INVALID_TOKEN));
    }

    @Test
    @DisplayName("카카오 서버 장애(5xx)면 502 OAUTH2_KAKAO_API_ERROR 예외를 던진다")
    void kakaoServerError_throwsApiError() {
        kakaoServer.expect(requestTo(USER_INFO_URL)).andRespond(withServerError());

        assertThatThrownBy(() -> kakaoApiClient.getUserInfo("token"))
                .isInstanceOfSatisfying(NeurousException.class,
                        e -> assertThat(e.getErrorMessage()).isEqualTo(ErrorMessage.OAUTH2_KAKAO_API_ERROR));
    }

    @Test
    @DisplayName("카카오에 연결하지 못하면 502 OAUTH2_KAKAO_API_ERROR 예외를 던진다")
    void kakaoUnreachable_throwsApiError() {
        kakaoServer.expect(requestTo(USER_INFO_URL)).andRespond(request -> {
            throw new IOException("connect timed out");
        });

        assertThatThrownBy(() -> kakaoApiClient.getUserInfo("token"))
                .isInstanceOfSatisfying(NeurousException.class,
                        e -> assertThat(e.getErrorMessage()).isEqualTo(ErrorMessage.OAUTH2_KAKAO_API_ERROR));
    }

    @Test
    @DisplayName("정상 응답이면 사용자 정보를 돌려준다")
    void success_returnsUserInfo() {
        kakaoServer.expect(requestTo(USER_INFO_URL))
                .andRespond(withSuccess("{\"id\":12345,\"kakao_account\":{\"email\":\"a@b.c\"}}", MediaType.APPLICATION_JSON));

        assertThat(kakaoApiClient.getUserInfo("token").getProviderId()).isEqualTo("12345");
    }
}