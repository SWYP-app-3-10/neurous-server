package com.example.server.global.security.config;

import java.util.List;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.http.HttpMethod;

import com.example.server.global.exception.dto.ErrorResponse;
import com.example.server.global.exception.message.ErrorMessage;
import com.example.server.global.security.jwt.JwtAuthenticationFilter;

import lombok.RequiredArgsConstructor;

@Slf4j
@RequiredArgsConstructor
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

	private final JwtAuthenticationFilter jwtAuthenticationFilter;
	private final ObjectMapper objectMapper = new ObjectMapper();

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		return http
				.cors(cors -> cors.configurationSource(corsConfigurationSource()))
				.csrf(AbstractHttpConfigurer::disable)
				.formLogin(AbstractHttpConfigurer::disable)
				.httpBasic(AbstractHttpConfigurer::disable)
				.sessionManagement(session ->
					session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
			)
			.exceptionHandling(exception -> exception
					.authenticationEntryPoint((request, response, authException) -> {

						// 필터가 남긴 실패 이유가 있으면 그걸 쓰고, 없으면(토큰 없음) AUTH1008
						ErrorMessage errorMessage =
								request.getAttribute(JwtAuthenticationFilter.AUTH_ERROR_ATTRIBUTE) instanceof ErrorMessage reason
										? reason : ErrorMessage.NEED_CERTIFICATION;

						log.warn("[{}] 인증 실패: method={} uri={} ip={} ua={} authHeaderPresent={} msg={}",
								errorMessage.getCode(),
								request.getMethod(),
								request.getRequestURI(),
								request.getRemoteAddr(),
								request.getHeader("User-Agent"),
								request.getHeader("Authorization") != null,
								authException != null ? authException.getMessage() : null
						);

						ErrorResponse errorResponse = ErrorResponse.of(errorMessage);
						response.setContentType("application/json;charset=UTF-8");
						response.setStatus(errorResponse.status());
						response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
					})
			)
			.authorizeHttpRequests(auth -> auth
					.requestMatchers(
							"/api/auth/login/**",
							"/api/auth/refresh",
							"/swagger-ui/**",
							"/v3/api-docs/**",
							"/swagger-ui.html",
							"/swagger-resources/**",
							"/actuator/health",
							"/actuator/prometheus",
							"/local-storage/**"
							).permitAll()
					.requestMatchers(HttpMethod.GET, "/api/levels/*").permitAll()
					.anyRequest().authenticated() // 나머지 요청은 인증 필요
			)
			// JWT 필터 추가
			.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
			.build();
	}

	@Bean
	public CorsConfigurationSource corsConfigurationSource() {
		return request -> {
			CorsConfiguration configuration = new CorsConfiguration();
			configuration.setAllowedOrigins(List.of("http://localhost:3000"));
			configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
			configuration.setAllowedHeaders(List.of("*"));
			configuration.setAllowCredentials(true);
			configuration.setMaxAge(3600L);
			configuration.setExposedHeaders(List.of("Authorization"));
			return configuration;
		};
	}

}
