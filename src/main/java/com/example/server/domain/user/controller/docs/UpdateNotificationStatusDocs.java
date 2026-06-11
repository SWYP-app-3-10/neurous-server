package com.example.server.domain.user.controller.docs;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Operation(
        summary = "알림 수신여부 설정 업데이트",
        description = "사용자 알림 수신 여부를 설정합니다."
)
@ApiResponse(
        responseCode = "200",
        description = "알림 수신여부 설정 완료."
)
@ApiResponse(
        responseCode = "401",
        description = "세션이 만료되었습니다. 다시 로그인해주세요"
)
@ApiResponse(
        responseCode = "404",
        description = "해당 사용자를 찾을 수 없습니다."
)
public @interface UpdateNotificationStatusDocs {
}
