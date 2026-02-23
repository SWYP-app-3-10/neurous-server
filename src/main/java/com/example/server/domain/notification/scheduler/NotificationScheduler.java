package com.example.server.domain.notification.scheduler;

import com.example.server.domain.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationScheduler {
    private final NotificationService notificationService;

    @Scheduled(cron = "0 0 8,18 * * *", zone = "Asia/Seoul")
    public void notificationScheduler() throws Exception {
        notificationService.sendToUser();
    }


}
