package com.example.server.domain.notification.controller.docs;

import com.example.server.domain.notification.dto.request.DeactivateTokenRequest;
import com.example.server.global.exception.dto.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Operation(
        summary = "FCM 토큰 비활성화",
        description = "로그아웃 시 해당 FCM 토큰을 비활성화 합니다."
)
@ApiResponse(
        responseCode = "200",
        description = "토큰을 비활성화 하였습니다.",
        content = @Content(
                schema = @Schema(
                        implementation = DeactivateTokenRequest.class
                )
        )
)
@ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(
                schema = @Schema(implementation = ErrorResponse.class)
        )
)
public @interface DeactivateTokenDocs {
}
