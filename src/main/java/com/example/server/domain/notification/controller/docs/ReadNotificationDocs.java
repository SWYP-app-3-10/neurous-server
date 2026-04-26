package com.example.server.domain.notification.controller.docs;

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
        summary = "알림 읽음 처리",
        description = "사용자가 알림을 읽었을 때 읽음 처리를 수행합니다."
)
@ApiResponse(
        responseCode = "200",
        description = "읽음 처리가 완료되었습니다."
)
@ApiResponse(
        responseCode = "401",
        description = "인증 실패",
        content = @Content(
                schema = @Schema(implementation = ErrorResponse.class)
        )
)
public @interface ReadNotificationDocs {
}
