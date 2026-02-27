package com.example.server.domain.notification.controller.docs;

import com.example.server.domain.content.dto.response.ExploreResponse;
import com.example.server.domain.notification.dto.request.SaveTokenRequest;
import com.example.server.domain.notification.dto.response.NotificationResponse;
import com.example.server.global.annotation.CurrentUserId;
import com.example.server.global.exception.dto.SuccessResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

@Tag(name = "사용자 알림 API", description = "사용자별 FCM 토큰 저장 및 알림 관련 api")
public interface NotificationControllerDocs {

    @SaveTokenDocs
    SuccessResponse<ExploreResponse> saveToken(
            @RequestBody SaveTokenRequest request
    );

    @GetNotificationDocs
    SuccessResponse<NotificationResponse> getNotificationList(
            @CurrentUserId Long userId
    );

    @ReadNotificationDocs
    SuccessResponse<?> readNotification(
      @CurrentUserId Long userId,
      @PathVariable Long notificationId
    );
}
