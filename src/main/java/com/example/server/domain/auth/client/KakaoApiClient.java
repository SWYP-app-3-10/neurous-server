package com.example.server.domain.auth.client;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import com.example.server.domain.auth.dto.KakaoUserInfo;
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
public class KakaoApiClient implements OAuthClient {

	private final RestTemplate restTemplate;
	private final OAuthProperties oAuthProperties;

	@Override
	public OAuthProvider getProvider() {
		return OAuthProvider.KAKAO;
	}

	@Override
	public OAuthUserInfo getUserInfo(String accessToken) {
		try {
			return callKakaoUserInfoApi(accessToken);
		} catch (HttpClientErrorException e) {   // 4xx: 앱이 보낸 토큰 문제
			log.warn("[kakao-userinfo] 토큰 거부 status={} body={}", e.getStatusCode().value(), e.getResponseBodyAsString());
			throw new NeurousException(ErrorMessage.OAUTH2_INVALID_TOKEN, e);
		} catch (RestClientException e) {        // 5xx, 연결 실패, 타임아웃: 카카오 쪽 문제
			log.error("[kakao-userinfo] 카카오 API 호출 실패", e);
			throw new NeurousException(ErrorMessage.OAUTH2_KAKAO_API_ERROR, e);
		}
	}

	private KakaoUserInfo callKakaoUserInfoApi(String accessToken) {
		String url = oAuthProperties.getKakao().getUserInfoUrl();
		HttpHeaders headers = createAuthHeaders(accessToken);
		HttpEntity<Void> request = new HttpEntity<>(headers);

		ResponseEntity<KakaoUserInfo> response = restTemplate.exchange(url, HttpMethod.GET, request,
				KakaoUserInfo.class);

		KakaoUserInfo body = response.getBody();
		if (body == null) {
			log.error("카카오 API 응답 바디가 비어있습니다.");
			throw new NeurousException(ErrorMessage.OAUTH2_KAKAO_API_ERROR);
		}
		return body;
	}

	private HttpHeaders createAuthHeaders(String accessToken) {
		HttpHeaders headers = new HttpHeaders();
		headers.set("Authorization", "Bearer " + accessToken);

		headers.set("Content-type", "application/x-www-form-urlencoded;charset=utf-8");

		return headers;
	}

	@Override
	public void unlink(String accessToken) {
		try {
			HttpHeaders headers = new HttpHeaders();
			headers.setBearerAuth(accessToken);

			HttpEntity<Void> request = new HttpEntity<>(headers);

			restTemplate.exchange(
					oAuthProperties.getKakao().getUnlinkUrl(),
					HttpMethod.POST,
					request,
					String.class
			);
		} catch (HttpClientErrorException e) {
			log.warn("[kakao-unlink] 토큰 거부 status={} body={}", e.getStatusCode().value(), e.getResponseBodyAsString());
			throw new NeurousException(ErrorMessage.OAUTH2_INVALID_TOKEN, e);
		} catch (RestClientException e) {
			log.error("[kakao-unlink] 카카오 API 호출 실패", e);
			throw new NeurousException(ErrorMessage.OAUTH2_KAKAO_API_ERROR, e);
		}
	}
}