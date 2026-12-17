package com.example.server.domain.auth.client;

import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import com.example.server.domain.auth.dto.GoogleUserInfo;
import com.example.server.domain.auth.dto.OAuthUserInfo;
import com.example.server.domain.auth.enums.OAuthProvider;
import com.example.server.global.exception.message.ErrorMessage;
import com.example.server.global.exception.model.NeurousException;
import com.example.server.global.security.oauth.OAuthProperties;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@Component
public class GoogleApiClient implements OAuthClient {

	private final RestTemplate restTemplate;
	private final OAuthProperties oAuthProperties;

	@Override
	public OAuthProvider getProvider() {
		return OAuthProvider.GOOGLE;
	}

	@Override
	public OAuthUserInfo getUserInfo(String accessToken) {
		try {
			return googleUserInfo(accessToken);
		} catch (HttpClientErrorException e) {
			log.warn("[google-userinfo] 토큰 거부 status={} body={}", e.getStatusCode().value(), e.getResponseBodyAsString());
			throw new NeurousException(ErrorMessage.OAUTH2_INVALID_TOKEN, e);
		} catch (RestClientException e) {
			log.error("[google-userinfo] 구글 API 호출 실패", e);
			throw new NeurousException(ErrorMessage.OAUTH2_GOOGLE_API_ERROR, e);
		}
	}

	private GoogleUserInfo googleUserInfo(String accessToken) {
		String url = oAuthProperties.getGoogle().getUserInfoUrl();
		HttpHeaders headers = createAuthHeaders(accessToken);
		HttpEntity<Void> request = new HttpEntity<>(headers);

		ResponseEntity<GoogleUserInfo> response = restTemplate.exchange(
				url,
				HttpMethod.GET,
				request,
				GoogleUserInfo.class
		);

		GoogleUserInfo body = response.getBody();
		if (body == null) {   // 추가: 카카오처럼 빈 응답 처리 (지금은 null이 그대로 넘어가 다른 곳에서 터짐)
			log.error("[google-userinfo] 구글 API 응답 바디가 비어있습니다.");
			throw new NeurousException(ErrorMessage.OAUTH2_GOOGLE_API_ERROR);
		}
		return body;
	}

	private HttpHeaders createAuthHeaders(String accessToken) {
		HttpHeaders headers = new HttpHeaders();
		headers.set("Authorization", "Bearer " + accessToken);
		return headers;
	}

	@Override
	public void unlink(String token) {
		String url = oAuthProperties.getGoogle().getRevokeUrl();

		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

		MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
		body.add("token", token);

		HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);

		try {
			ResponseEntity<String> response = restTemplate.exchange(
					url,
					HttpMethod.POST,
					request,
					String.class
			);

			log.info("[google-unlink] success status={} body={}",
					response.getStatusCode().value(),
					sanitize(response.getBody())
			);

		} catch (HttpClientErrorException e) {
			log.warn("[google-unlink] 토큰 거부 status={} body={}", e.getStatusCode().value(), e.getResponseBodyAsString());
			throw new NeurousException(ErrorMessage.OAUTH2_INVALID_TOKEN, e);
		} catch (RestClientException e) {
			log.error("[google-unlink] 구글 API 호출 실패", e);
			throw new NeurousException(ErrorMessage.OAUTH2_GOOGLE_API_ERROR, e);
		}
	}

	private String sanitize(String body) {
		if (body == null) return null;
		return body;
	}
}