package com.example.server.domain.notification.service;

import com.example.server.domain.notification.dto.response.NotificationResponse;
import com.example.server.domain.notification.entity.FcmToken;
import com.example.server.domain.notification.entity.NotificationHistory;
import com.example.server.domain.notification.repository.NotificationHistoryRepository;
import com.example.server.domain.notification.repository.NotificationRepository;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.repository.UserRepository;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final NotificationHistoryRepository notificationHistoryRepository;

    public void saveToken(Long userId, String token, FcmToken.Platform platform) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("유저 없음"));

        FcmToken fcmToken = notificationRepository.findByUserId(user.getId())
                .orElse(null);

        if(fcmToken != null)
            return;

        fcmToken = FcmToken.builder()
                .userId(user.getId())
                .token(token)
                .platformType(platform)
                .build();

        notificationRepository.save(fcmToken);
    }

    public void sendToUser() throws Exception{

        List<User> userList = userRepository.findAll();

        String title = "";
        String body = "";

        LocalTime now = LocalTime.now();

        if (now.getHour() == 8) {
            title = "오늘의 글 읽기로 하루를 시작해요";
            body = "관심사에 딱 맞는 오늘의 글이 도착했어요";
        } else if (now.getHour() == 18) {
            title = "글 읽기로 하루를 마무리해요";
            body = "지금 읽기 좋은 글들이 준비되어 있어요";
        }

        for(User user : userList){
            try{
                FcmToken fcmToken = notificationRepository.findByUserId(user.getId())
                        .orElse(null);

                if (fcmToken == null || fcmToken.getToken() == null || fcmToken.getToken().isBlank()) {
                    log.info("토큰 없음 userId={}", user.getId());
                    continue;
                }

                Message message = Message.builder()
                        .setToken(fcmToken.getToken())
                        .setNotification(Notification.builder()
                                .setTitle(title)
                                .setBody(body)
                                .build())
                        .build();

                FirebaseMessaging.getInstance().send(message);

                saveNotificationHistory(user.getId(), title, body);

            }catch (Exception e){
                log.error("푸시 발송 실패. userId={}",user.getId(), e);
            }
        }
    }

    public void saveNotificationHistory(Long userId, String title, String body){
        NotificationHistory notificationHistory = NotificationHistory.builder()
                .userId(userId)
                .title(title)
                .body(body)
                .isRead(false)
                .build();

        notificationHistoryRepository.save(notificationHistory);
    }

    public List<NotificationResponse> getNotificationList(Long userId){
        LocalDateTime sevenDaysAgo = LocalDateTime.now().minusDays(7);

        return notificationHistoryRepository
                .findByUserIdAndCreatedAtGreaterThanEqualOrderByCreatedAtDesc(userId, sevenDaysAgo)
                .stream()
                .map(NotificationResponse::from)
                .toList();
    }

}
