package com.example.server.domain.auth.service;

import com.example.server.global.exception.message.ErrorMessage;
import com.example.server.global.exception.model.NeurousException;
import com.example.server.global.logging.LogMasker;
import com.example.server.global.security.oauth.OAuthProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.RestClientResponseException;

@Slf4j
@Service
@RequiredArgsConstructor
public class AppleOAuthTokenService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final OAuthProperties oAuthProperties;
    private final AppleClientSecretProvider appleClientSecretProvider;

    /**
     * (최초 1회만 내려오는 경우가 많음) authorizationCode로 refresh_token 확보
     */
    @Transactional(readOnly = true)
    public String exchangeAuthorizationCodeForRefreshToken(String authorizationCode) {
        try {
            OAuthProperties.Apple apple = oAuthProperties.getApple();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("grant_type", "authorization_code");
            body.add("code", authorizationCode);
            body.add("client_id", apple.getClientId());
            body.add("client_secret", appleClientSecretProvider.createClientSecret());

            HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);

            ResponseEntity<String> response = restTemplate.postForEntity(
                    apple.getTokenUrl(),
                    request,
                    String.class
            );

            log.info("[APPLE][TOKEN] status={}", response.getStatusCode());   // 본문에는 토큰이 있으므로 남기지 않음

            JsonNode node = objectMapper.readTree(response.getBody());
            return node.path("refresh_token").asText(null);
        } catch (HttpClientErrorException e) {      // 4xx: 인가 코드 만료·재사용 등
            log.warn("[APPLE][TOKEN][FAIL] status={} body={}", e.getStatusCode().value(), LogMasker.truncate(e.getResponseBodyAsString()));
            throw new NeurousException(ErrorMessage.OAUTH2_INVALID_TOKEN, e);
        } catch (RestClientException | JsonProcessingException e) {   // 5xx, 연결 실패, 응답 해석 실패
            log.error("[APPLE][TOKEN][FAIL] 애플 API 호출 실패", e);
            throw new NeurousException(ErrorMessage.OAUTH2_APPLE_API_ERROR, e);
        }
    }

    public void revokeByRefreshToken(String refreshToken) {
        try {
            OAuthProperties.Apple apple = oAuthProperties.getApple();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("client_id", apple.getClientId());
            body.add("client_secret", appleClientSecretProvider.createClientSecret());
            body.add("token", refreshToken);
            body.add("token_type_hint", "refresh_token");

            HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);

            restTemplate.postForEntity(
                    apple.getRevokeUrl(),
                    request,
                    String.class
            );
        } catch (HttpClientErrorException e) {
            log.warn("[APPLE][TOKEN][FAIL] status={} body={}", e.getStatusCode().value(), LogMasker.truncate(e.getResponseBodyAsString()));
            throw new NeurousException(ErrorMessage.OAUTH2_INVALID_TOKEN, e);
        } catch (RestClientException e) {
            log.error("[APPLE][REVOKE][FAIL] 애플 API 호출 실패", e);
            throw new NeurousException(ErrorMessage.OAUTH2_APPLE_API_ERROR, e);
        }
    }
}