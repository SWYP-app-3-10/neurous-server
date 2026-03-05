package com.example.server.domain.notification.controller.docs;

import com.example.server.domain.notification.dto.response.NotificationResponse;
import com.example.server.global.exception.dto.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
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
        summary = "사용자별 알림 리스트를 조회",
        description = "사용자별로 7일 전까지의 알림을 조회합니다."
)
@ApiResponse(
        responseCode = "200",
        description = "알림 리스트 조회 완료하였습니다.",
        content = @Content(
                array = @ArraySchema(
                        schema = @Schema(implementation = NotificationResponse.class)
                )
        )
)
@ApiResponse(
        responseCode = "401",
        description = "사용자 인증에 실패하였습니다.",
        content = @Content(
                schema = @Schema(implementation = ErrorResponse.class)
        )
)
public @interface GetNotificationDocs {
}
