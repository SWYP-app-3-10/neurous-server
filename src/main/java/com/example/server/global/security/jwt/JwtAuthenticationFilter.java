package com.example.server.global.security.jwt;

import java.io.IOException;
import java.util.Collections;

import com.example.server.global.exception.message.ErrorMessage;
import com.example.server.global.logging.MdcKeys;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.slf4j.MDC;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import com.example.server.global.security.principal.UserPrincipal;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

	private static final String AUTHORIZATION_HEADER = "Authorization";
	private static final String BEARER_PREFIX = "Bearer ";

	// 토큰 검증에 실패한 이유를 인증 진입점(SecurityConfig)에 전달하는 요청 속성 이름
	public static final String AUTH_ERROR_ATTRIBUTE = "AUTH_ERROR";

	private final JwtTokenProvider jwtTokenProvider;

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
		FilterChain filterChain) throws ServletException, IOException {

		try {
			authenticateRequest(request);
		} catch (Exception e) {
			log.error("JWT 인증 실패", e);
			SecurityContextHolder.clearContext();
		}

		filterChain.doFilter(request, response);
	}

	private void authenticateRequest(HttpServletRequest request) {
		String token = extractTokenFromRequest(request);

		if (token == null) {
			return;
		}

		try {
			Claims claims = jwtTokenProvider.parseClaims(token);
			setAuthentication(new UserPrincipal(Long.valueOf(claims.getSubject()), claims.get("email", String.class)));
		} catch (ExpiredJwtException e) {                         // 만료 → 앱은 토큰 갱신
			request.setAttribute(AUTH_ERROR_ATTRIBUTE, ErrorMessage.EXPIRED_TOKEN);
		} catch (JwtException | IllegalArgumentException e) {   // 위조·형식 오류 → 앱은 재로그인
			request.setAttribute(AUTH_ERROR_ATTRIBUTE, ErrorMessage.INVALID_TOKEN);
		}
	}

	private String extractTokenFromRequest(HttpServletRequest request) {
		String bearerToken = request.getHeader(AUTHORIZATION_HEADER);

		if (hasBearerToken(bearerToken)) {
			return extractToken(bearerToken);
		}

		return null;
	}

	private boolean hasBearerToken(String bearerToken) {
		return StringUtils.hasText(bearerToken) && bearerToken.startsWith(BEARER_PREFIX);
	}

	private String extractToken(String bearerToken) {
		return bearerToken.substring(BEARER_PREFIX.length());
	}

	private void setAuthentication(UserPrincipal principal) {
		UsernamePasswordAuthenticationToken authentication =
				new UsernamePasswordAuthenticationToken(principal, null, Collections.emptyList());

		SecurityContextHolder.getContext().setAuthentication(authentication);
		MDC.put(MdcKeys.USER_ID, String.valueOf(principal.getUserId()));   // 이메일은 개인정보라 넣지 않음
	}
}
