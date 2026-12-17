package com.example.server.global.docs;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@ApiResponses({
	@ApiResponse(
		responseCode = "401",
		description = "인증 실패 (토큰 없음 AUTH1008, 만료 AUTH1002, 유효하지 않음 AUTH1001)",
		content = @Content(
			mediaType = "application/json",
			schema = @Schema(ref = "#/components/schemas/ErrorResponse"),
			examples = @ExampleObject(
				name = "UnauthorizedError",
				summary = "인증 실패 예시",
				value = """
					{
						"status": 401,
						"code": "AUTH1008",
						"message": "인증이 필요합니다"
					}
					"""
			)
		)
	),
	@ApiResponse(
		responseCode = "404",
		description =  "리소스를 찾을 수 없습니다 (code는 API마다 다름)",
		content = @Content(
			schema = @Schema(ref = "#/components/schemas/ErrorResponse"),
			examples = @ExampleObject(
				name = "NotFoundError",
				value = """
					{
						"status": 404,
						"code": "USER3001",
						"message": "유저를 찾을 수 없습니다"
					}
					"""
			)
		)
	),
	@ApiResponse(
		responseCode = "500",
		description = "서버 내부 오류",
		content = @Content(
			schema = @Schema(ref = "#/components/schemas/ErrorResponse"),
			examples = @ExampleObject(
				name = "ServerError",
				value = """
					{
						"status": 500,
						"code": "INT5000",
						"message": "서버 내부 오류가 발생했습니다."
					}
					"""
			)
		)
	)
})
public @interface ApiErrorStandard {
}
