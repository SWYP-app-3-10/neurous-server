package com.example.server.domain.notification.controller;

import com.example.server.domain.notification.controller.docs.NotificationControllerDocs;
import com.example.server.domain.notification.dto.request.DeactivateTokenRequest;
import com.example.server.domain.notification.dto.request.SaveTokenRequest;
import com.example.server.domain.notification.dto.response.NotificationResponse;
import com.example.server.domain.notification.service.NotificationService;
import com.example.server.global.annotation.CurrentUserId;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/notification")
public class NotificationController implements NotificationControllerDocs {
    private final NotificationService notificationService;

    @PostMapping("/token")
    public ResponseEntity<?> saveToken(@RequestBody SaveTokenRequest request) {
        notificationService.saveToken(request.userId(), request.token(), request.platform());
        return ResponseEntity.ok(Map.of(
                "message", "토큰 저장 완료"
        ));
    }

    @GetMapping("/get")
    public ResponseEntity<List<NotificationResponse>> getNotificationList(@CurrentUserId Long userId){
        return ResponseEntity.ok(notificationService.getNotificationList(userId));
    }

    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<?> readNotification(
            @CurrentUserId Long userId,
            @PathVariable Long notificationId
    ){
        notificationService.readNotification(userId, notificationId);

        return ResponseEntity.ok(Map.of(
                "message", "알림 읽음 처리 완료"
        ));
    }

    @PatchMapping("/token/deactivate")
    public ResponseEntity<?> deactivateToken(
            @CurrentUserId Long userId,
            @RequestBody DeactivateTokenRequest request
            ){
        notificationService.deactivateToken(userId, request.token());

        return ResponseEntity.ok(Map.of(
                "message", "토큰 비활성화 완료"
        ));
    }

//    @PostMapping("/toggle")
//    public ResponseEntity<?> toggleNotification(@CurrentUserId Long userId){
//        notificationService.toggleNotification(userId);
//        return ResponseEntity.ok(Map.of(
//                "message", "알림 수신 여부 설정 완료"
//        ));
//    }
}
