package com.example.server.global.security.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.security.access.prepost.PreAuthorize;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@PreAuthorize("isAuthenticated()")
@ApiResponses(value = {
		@ApiResponse(
				responseCode = "401",
				description = "인증 실패 (토큰 없음 AUTH1008, 만료 AUTH1002, 유효하지 않음 AUTH1001)",
				content = @Content(examples = {
						@ExampleObject(
								name = "토큰 없음",
								value = """
					{
						"status": 401,
						"code": "AUTH1008",
						"message": "인증이 필요합니다"
					}
					"""
						),
						@ExampleObject(
								name = "토큰 만료 (토큰 갱신 후 재시도)",
								value = """
					{
						"status": 401,
						"code": "AUTH1002",
						"message": "만료된 토큰입니다"
					}
					"""
						),
						@ExampleObject(
								name = "유효하지 않은 토큰 (재로그인)",
								value = """
					{
						"status": 401,
						"code": "AUTH1001",
						"message": "유효하지 않은 토큰입니다"
					}
					"""
						)
				})
		),
		@ApiResponse(
				responseCode = "403",
				description = "접근 권한이 없는 사용자",
				content = @Content(examples = @ExampleObject(
						value = """
				{
					"status": 403,
					"code": "AUTH1003",
					"message": "접근이 거부되었습니다"
				}
				"""
				))
		)
})
public @interface AuthenticatedApi {

	String DEFAULT_REASON = "인증 필요";

	/**
	 * API의 인증 요구 사유를 명시 (문서화 목적)
	 */
	String reason() default DEFAULT_REASON;
}