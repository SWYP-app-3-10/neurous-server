package com.example.server.domain.character.controller.docs;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import com.example.server.domain.character.dto.RewardStandardResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Operation(
		summary = "경험치/포인트 보상 기준 조회",
		description = "경험치/포인트 설명(descriptions)과 실제 지급 기준(rewards)을 반환합니다. rewards 값은 서버 지급 로직(RewardType)과 동일합니다."
)
@ApiResponse(
		responseCode = "200",
		description = "조회 성공",
		content = @Content(schema = @Schema(implementation = RewardStandardResponse.class))
)
public @interface CheckRewardStandardDocs {
}