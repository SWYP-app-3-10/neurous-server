package com.example.server.domain.notification.controller.docs;

import com.example.server.domain.notification.dto.request.SaveTokenRequest;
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
        summary = "사용자별 FCM 토큰 저장",
        description = "알림 발송에 필요한 사용자별 FCM 토큰을 저장합니다."
)
@ApiResponse(
        responseCode = "200",
        description = "토큰 저장에 성공했습니다.",
        content = @Content(
                schema = @Schema(
                        implementation = SaveTokenRequest.class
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
public @interface SaveTokenDocs {
}
