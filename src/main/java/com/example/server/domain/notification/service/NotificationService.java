package com.example.server.domain.notification.service;

import com.example.server.domain.notification.entity.FcmToken;
import com.example.server.domain.notification.repository.NotificationRepository;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public void saveToken(Long userId, String token, FcmToken.Platform platform) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("유저 없음"));

        FcmToken fcmToken = FcmToken.builder()
                .userId(user.getId())
                .token(token)
                .platformType(platform)
                .build();

        notificationRepository.save(fcmToken);
    }

    public String sendToUser(Long userId) throws Exception {

        FcmToken fcmToken = notificationRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("해당 유저의 FCM 토큰이 없습니다."));

        String title = "가벼운 글 읽기로 하루를 시작해요";
        String body = "관심사에 딱 맞는 오늘의 글이 도착했어요";

        Message message = Message.builder()
                .setToken(fcmToken.getToken())
                .setNotification(Notification.builder()
                        .setTitle(title)
                        .setBody(body)
                        .build())
                .build();

        return FirebaseMessaging.getInstance().send(message);
    }
}
