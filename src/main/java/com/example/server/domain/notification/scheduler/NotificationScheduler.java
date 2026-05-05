package com.example.server.domain.notification.scheduler;

import com.example.server.domain.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationScheduler {
    private final NotificationService notificationService;

//    @Scheduled(cron = "0 0 8,18 * * *", zone = "Asia/Seoul")
    @Scheduled(cron = "0 0 15-23,0 * * *", zone = "Asia/Seoul") // 테스트를 위한 임시 설정
    public void notificationScheduler() throws Exception {
        notificationService.sendNotification();
        log.info("사용자에게 알림을 전송.");
    }

}
