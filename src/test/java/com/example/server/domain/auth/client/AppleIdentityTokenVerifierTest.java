package com.example.server.domain.auth.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.client.ExpectedCount.manyTimes;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import com.example.server.domain.auth.dto.OAuthUserInfo;
import com.example.server.domain.auth.service.AppleOAuthTokenService;
import com.example.server.global.exception.message.ErrorMessage;
import com.example.server.global.exception.model.NeurousException;
import com.example.server.global.security.oauth.OAuthProperties;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

class AppleIdentityTokenVerifierTest {

    private static final String JWK_SET_URI = "https://appleid.apple.com/auth/keys";
    private static final String ISSUER = "https://appleid.apple.com";
    private static final String OUR_APP = "com.example.neurous";

    private RSAKey appleKey;                 // 테스트용 "Apple" 키
    private MockRestServiceServer appleServer;
    private AppleApiClient appleApiClient;

    @BeforeEach
    void setUp() throws Exception {
        appleKey = new RSAKeyGenerator(2048).keyID("test-key").generate();

        RestTemplate restTemplate = new RestTemplate();
        appleServer = MockRestServiceServer.bindTo(restTemplate).build();

        OAuthProperties oAuthProperties = new OAuthProperties();
        oAuthProperties.getApple().setAudiences(List.of(OUR_APP));

        AppleIdentityTokenVerifier verifier = new AppleIdentityTokenVerifier(restTemplate, oAuthProperties);
        appleApiClient = new AppleApiClient(Jackson2ObjectMapperBuilder.json().build(),
                mock(AppleOAuthTokenService.class), verifier);
    }

    private void appleServesPublicKey() {
        appleServer.expect(manyTimes(), requestTo(JWK_SET_URI))
                .andRespond(withSuccess(new JWKSet(appleKey.toPublicJWK()).toString(), MediaType.APPLICATION_JSON));
    }

    private String token(RSAKey signingKey, String issuer, String audience, Instant expiresAt) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(issuer).audience(audience).subject("000123.apple-user-id")
                .claim("email", "user@example.com").claim("email_verified", "true")
                .issueTime(new Date()).expirationTime(Date.from(expiresAt)).build();
        SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256)
                .keyID(signingKey.getKeyID()).type(JOSEObjectType.JWT).build(), claims);
        jwt.sign(new RSASSASigner(signingKey));
        return jwt.serialize();
    }

    private void assertInvalidToken(String identityToken) {
        assertThatThrownBy(() -> appleApiClient.getUserInfo(identityToken))
                .isInstanceOfSatisfying(NeurousException.class,
                        e -> assertThat(e.getErrorMessage()).isEqualTo(ErrorMessage.OAUTH2_INVALID_TOKEN));
    }

    @Test
    @DisplayName("Apple 키로 서명된 정상 토큰이면 사용자 정보를 돌려준다")
    void validToken_returnsUserInfo() throws Exception {
        appleServesPublicKey();

        OAuthUserInfo info = appleApiClient.getUserInfo(token(appleKey, ISSUER, OUR_APP, Instant.now().plusSeconds(600)));

        assertThat(info.getProviderId()).isEqualTo("000123.apple-user-id");
        assertThat(info.getEmail()).isEqualTo("user@example.com");
    }

    @Test
    @DisplayName("서명 없이 직접 만든 토큰은 거부한다")
    void unsignedForgedToken_isRejected() {
        appleServesPublicKey();
        Base64.Encoder enc = Base64.getUrlEncoder().withoutPadding();
        String forged = enc.encodeToString("{\"alg\":\"none\"}".getBytes(StandardCharsets.UTF_8)) + "."
                + enc.encodeToString(("{\"iss\":\"" + ISSUER + "\",\"aud\":\"" + OUR_APP
                + "\",\"sub\":\"000123.victim\",\"exp\":9999999999}").getBytes(StandardCharsets.UTF_8)) + ".";

        assertInvalidToken(forged);
    }

    @Test
    @DisplayName("Apple이 아닌 키로 서명한 토큰은 거부한다")
    void tokenSignedByOtherKey_isRejected() throws Exception {
        appleServesPublicKey();
        RSAKey attackerKey = new RSAKeyGenerator(2048).keyID("test-key").generate();

        assertInvalidToken(token(attackerKey, ISSUER, OUR_APP, Instant.now().plusSeconds(600)));
    }

    @Test
    @DisplayName("다른 앱용 토큰(aud 불일치)은 거부한다")
    void tokenForOtherApp_isRejected() throws Exception {
        appleServesPublicKey();

        assertInvalidToken(token(appleKey, ISSUER, "com.other.app", Instant.now().plusSeconds(600)));
    }

    @Test
    @DisplayName("발급자(iss)가 Apple이 아닌 토큰은 거부한다")
    void tokenFromOtherIssuer_isRejected() throws Exception {
        appleServesPublicKey();

        assertInvalidToken(token(appleKey, "https://evil.example", OUR_APP, Instant.now().plusSeconds(600)));
    }

    @Test
    @DisplayName("만료된 토큰은 거부한다")
    void expiredToken_isRejected() throws Exception {
        appleServesPublicKey();

        assertInvalidToken(token(appleKey, ISSUER, OUR_APP, Instant.now().minusSeconds(3600)));
    }

    @Test
    @DisplayName("형식이 깨진 토큰은 401로 거부한다")
    void malformedToken_isRejected() {
        assertInvalidToken("abc");
    }

    @Test
    @DisplayName("Apple 공개키를 받아오지 못하면 502 OAUTH2_APPLE_API_ERROR")
    void appleKeyServerDown_throwsApiError() {
        appleServer.expect(manyTimes(), requestTo(JWK_SET_URI)).andRespond(withServerError());

        assertThatThrownBy(() -> appleApiClient.getUserInfo("eyJhbGciOiJSUzI1NiIsImtpZCI6InRlc3Qta2V5In0.eyJzdWIiOiJ4In0.c2ln"))
                .isInstanceOfSatisfying(NeurousException.class,
                        e -> assertThat(e.getErrorMessage()).isEqualTo(ErrorMessage.OAUTH2_APPLE_API_ERROR));
    }
}