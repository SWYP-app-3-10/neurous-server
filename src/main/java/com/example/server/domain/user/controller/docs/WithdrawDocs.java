package com.example.server.domain.user.controller.docs;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Operation(
        summary = "회원 탈퇴",
        description = """
                회원 탈퇴를 진행합니다.

                - unlinkSocial=true: 소셜 연결 끊기 시도
                - providerAccessToken: 구글/네이버/카카오 등의 provider accessToken(유저 accessToken과 다름)
                - appleAuthorizationCode: Apple 연결 끊기에 필요한 값(Apple 로그인 유저일 때)

                소셜 서비스가 providerAccessToken·appleAuthorizationCode를 거부하면
                401 OAUTH2011을 응답합니다. 이 경우 소셜 로그인을 다시 해서 새 값을 받아야 합니다.
                (서버 로그인 인증 실패 401은 AUTH1008·AUTH1002·AUTH1001)
                """
)
@ApiResponses({
        @ApiResponse(responseCode = "200", description = "탈퇴 성공"),
        @ApiResponse(
                responseCode = "400",
                description = "소셜 연결 끊기에 필요한 값(providerAccessToken, appleAuthorizationCode)이 없음",
                content = @Content(
                        mediaType = APPLICATION_JSON_VALUE,
                        examples = @ExampleObject(
                                name = "BadRequest",
                                value = """
                                {
                                  "status": 400,
                                  "code": "NS1001",
                                  "message": "요청한 값이 유효하지 않습니다"
                                }
                                """
                        )
                )
        ),
        @ApiResponse(responseCode = "500", description = "서버 오류"),
        @ApiResponse(responseCode = "502", description = "소셜 서비스(카카오·구글·네이버·애플) 장애로 연결 끊기 실패")
})
public @interface WithdrawDocs {
}