package com.example.server.domain.auth.client;

import java.util.Base64;

import com.example.server.domain.auth.service.AppleOAuthTokenService;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import com.example.server.domain.auth.dto.AppleUserInfo;
import com.example.server.domain.auth.dto.OAuthUserInfo;
import com.example.server.domain.auth.enums.OAuthProvider;
import com.example.server.global.exception.message.ErrorMessage;
import com.example.server.global.exception.model.NeurousException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@Component
public class AppleApiClient implements OAuthClient {

	private final ObjectMapper objectMapper;
	private final AppleOAuthTokenService appleOAuthTokenService;
	private final AppleIdentityTokenVerifier appleIdentityTokenVerifier;

	@Override
	public OAuthProvider getProvider() {
		return OAuthProvider.APPLE;
	}

	@Override
	public OAuthUserInfo getUserInfo(String identityToken) {
		Jwt jwt = appleIdentityTokenVerifier.verify(identityToken);   // 서명·발급자·대상·만료 검증
		return objectMapper.convertValue(jwt.getClaims(), AppleUserInfo.class);
	}

	/**
	 * 서명 검증 없이 페이로드만 추출 (내부용)
	 */
	private String getUnverifiedPayload(String identityToken) {
		String[] parts = identityToken.split("\\.");
		if (parts.length < 2) {
			throw new NeurousException(ErrorMessage.INVALID_JWT_STRUCTURE);
		}
		return new String(Base64.getUrlDecoder().decode(parts[1]));
	}

	private void validateUserInfo(AppleUserInfo userInfo) {
		if (userInfo.getSub() == null || userInfo.getSub().isBlank()) {
			log.error("Apple Identity Token에 고유 식별자(sub)가 없습니다.");
			throw new NeurousException(ErrorMessage.INVALID_JWT_STRUCTURE);
		}
	}

	private Claims verifyToken(String identityToken) {
		return Jwts.parser()
				.build()
				.parseClaimsJwt(identityToken)
				.getBody();
	}

	@Override
	public void unlink(String refreshToken) {
		appleOAuthTokenService.revokeByRefreshToken(refreshToken);
	}
}