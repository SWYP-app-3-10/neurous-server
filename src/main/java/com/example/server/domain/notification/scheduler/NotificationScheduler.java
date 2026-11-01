package com.example.server.domain.notification.scheduler;

import com.example.server.domain.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Profile("prod")
@RequiredArgsConstructor
public class NotificationScheduler {
    private final NotificationService notificationService;

    @Scheduled(cron = "0 0 8,18 * * *", zone = "Asia/Seoul")
    public void notificationScheduler() throws Exception {
        notificationService.sendNotification();
        log.info("사용자에게 알림을 전송.");
    }

}
