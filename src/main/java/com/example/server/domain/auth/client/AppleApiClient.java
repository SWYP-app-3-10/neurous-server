package com.example.server.domain.auth.client;

import com.example.server.domain.auth.service.AppleOAuthTokenService;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import com.example.server.domain.auth.dto.AppleUserInfo;
import com.example.server.domain.auth.dto.OAuthUserInfo;
import com.example.server.domain.auth.enums.OAuthProvider;
import com.fasterxml.jackson.databind.ObjectMapper;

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

	@Override
	public void unlink(String refreshToken) {
		appleOAuthTokenService.revokeByRefreshToken(refreshToken);
	}
}