package com.example.server.domain.notification.controller;

import com.example.server.domain.notification.dto.SaveTokenRequest;
import com.example.server.domain.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/notification")
public class NotificationController {
    private final NotificationService notificationService;

    @PostMapping("/token")
    public ResponseEntity<?> saveToken(@RequestBody SaveTokenRequest request) {
        notificationService.saveToken(request.userId(), request.token(), request.platform());
        return ResponseEntity.ok(Map.of(
                "message", "토큰 저장 완료"
        ));
    }

}
