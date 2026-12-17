package com.example.server.domain.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import com.example.server.global.exception.message.ErrorMessage;
import com.example.server.global.exception.model.NeurousException;
import com.example.server.global.security.oauth.OAuthProperties;

class AppleOAuthTokenServiceTest {

    private static final String TOKEN_URL = "https://appleid.apple.com/auth/token";
    private static final String REVOKE_URL = "https://appleid.apple.com/auth/revoke";

    private MockRestServiceServer appleServer;
    private AppleOAuthTokenService appleOAuthTokenService;

    @BeforeEach
    void setUp() {
        RestTemplate restTemplate = new RestTemplate();
        appleServer = MockRestServiceServer.bindTo(restTemplate).build();   // 애플 서버 대신 가짜 응답

        AppleClientSecretProvider clientSecretProvider = mock(AppleClientSecretProvider.class);
        when(clientSecretProvider.createClientSecret()).thenReturn("test-client-secret");   // 실제 비밀키 없이 테스트

        appleOAuthTokenService = new AppleOAuthTokenService(restTemplate,
                Jackson2ObjectMapperBuilder.json().build(), new OAuthProperties(), clientSecretProvider);
    }

    private void assertThrows(Runnable call, ErrorMessage expected) {
        assertThatThrownBy(call::run)
                .isInstanceOfSatisfying(NeurousException.class,
                        e -> assertThat(e.getErrorMessage()).isEqualTo(expected));
    }

    @Test
    @DisplayName("인가 코드로 refresh token을 받아온다")
    void exchange_success_returnsRefreshToken() {
        appleServer.expect(requestTo(TOKEN_URL))
                .andRespond(withSuccess("{\"access_token\":\"a\",\"refresh_token\":\"apple-refresh\",\"id_token\":\"x.y.z\"}",
                        MediaType.APPLICATION_JSON));

        assertThat(appleOAuthTokenService.exchangeAuthorizationCodeForRefreshToken("code")).isEqualTo("apple-refresh");
    }

    @Test
    @DisplayName("인가 코드가 만료·재사용되어 애플이 거부(400)하면 401 OAUTH2_INVALID_TOKEN 예외를 던진다")
    void exchange_rejectedCode_throwsInvalidToken() {
        appleServer.expect(requestTo(TOKEN_URL))
                .andRespond(withBadRequest().contentType(MediaType.APPLICATION_JSON).body("{\"error\":\"invalid_grant\"}"));

        assertThrows(() -> appleOAuthTokenService.exchangeAuthorizationCodeForRefreshToken("used-code"),
                ErrorMessage.OAUTH2_INVALID_TOKEN);
    }

    @Test
    @DisplayName("토큰 발급 중 애플 서버 장애면 502 OAUTH2_APPLE_API_ERROR 예외를 던진다")
    void exchange_serverError_throwsApiError() {
        appleServer.expect(requestTo(TOKEN_URL)).andRespond(withServerError());

        assertThrows(() -> appleOAuthTokenService.exchangeAuthorizationCodeForRefreshToken("code"),
                ErrorMessage.OAUTH2_APPLE_API_ERROR);
    }

    @Test
    @DisplayName("애플 응답을 해석할 수 없으면 502 OAUTH2_APPLE_API_ERROR 예외를 던진다")
    void exchange_brokenResponse_throwsApiError() {
        appleServer.expect(requestTo(TOKEN_URL)).andRespond(withSuccess("not-json{", MediaType.APPLICATION_JSON));

        assertThrows(() -> appleOAuthTokenService.exchangeAuthorizationCodeForRefreshToken("code"),
                ErrorMessage.OAUTH2_APPLE_API_ERROR);
    }

    @Test
    @DisplayName("연결 해제(revoke)가 성공하면 예외 없이 끝난다")
    void revoke_success() {
        appleServer.expect(requestTo(REVOKE_URL)).andRespond(withSuccess());

        appleOAuthTokenService.revokeByRefreshToken("apple-refresh");

        appleServer.verify();
    }

    @Test
    @DisplayName("연결 해제 시 애플이 토큰을 거부(400)하면 401 OAUTH2_INVALID_TOKEN 예외를 던진다")
    void revoke_rejectedToken_throwsInvalidToken() {
        appleServer.expect(requestTo(REVOKE_URL)).andRespond(withBadRequest());

        assertThrows(() -> appleOAuthTokenService.revokeByRefreshToken("revoked-token"), ErrorMessage.OAUTH2_INVALID_TOKEN);
    }

    @Test
    @DisplayName("연결 해제 시 애플에 연결하지 못하면 502 OAUTH2_APPLE_API_ERROR 예외를 던진다")
    void revoke_unreachable_throwsApiError() {
        appleServer.expect(requestTo(REVOKE_URL)).andRespond(request -> {
            throw new IOException("connect timed out");
        });

        assertThrows(() -> appleOAuthTokenService.revokeByRefreshToken("token"), ErrorMessage.OAUTH2_APPLE_API_ERROR);
    }
}