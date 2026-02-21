package com.example.server.domain.notification.controller.docs;

import com.example.server.domain.content.controller.docs.GetExploreDocs;
import com.example.server.domain.content.dto.response.ExploreResponse;
import com.example.server.domain.notification.dto.SaveTokenRequest;
import com.example.server.global.annotation.CurrentUserId;
import com.example.server.global.exception.dto.SuccessResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

@Tag(name = "사용자 알림 API", description = "사용자별 FCM 토큰 저장 및 알림 발송")
public interface NotificationControllerDocs {

    @GetExploreDocs
    SuccessResponse<ExploreResponse> saveToken(
            @RequestBody SaveTokenRequest request
    );

}
