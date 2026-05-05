package com.example.server.domain.notification.controller.docs;

import com.example.server.domain.content.dto.response.ExploreResponse;
import com.example.server.domain.notification.dto.request.DeactivateTokenRequest;
import com.example.server.domain.notification.dto.request.SaveTokenRequest;
import com.example.server.domain.notification.dto.response.NotificationResponse;
import com.example.server.global.annotation.CurrentUserId;
import com.example.server.global.exception.dto.SuccessResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

@Tag(name = "사용자 알림 API", description = "사용자별 FCM 토큰 저장 및 알림 관련 api")
public interface NotificationControllerDocs {

    @SaveTokenDocs
    ResponseEntity<?> saveToken(
            @RequestBody SaveTokenRequest request
    );

    @GetNotificationDocs
    ResponseEntity<List<NotificationResponse>> getNotificationList(
            @CurrentUserId Long userId
    );

    @ReadNotificationDocs
    ResponseEntity<?> readNotification(
      @CurrentUserId Long userId,
      @PathVariable Long notificationId
    );

    @DeactivateTokenDocs
    ResponseEntity<?> deactivateToken(
            @CurrentUserId Long userId,
            @RequestBody DeactivateTokenRequest request
    );
}
