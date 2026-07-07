package com.example.server.domain.notification.dto.response;

import com.example.server.domain.notification.entity.NotificationHistory;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public record NotificationResponse(
    Long notificationId,
    String title,
    String body,
    String displayDate,
    boolean isRead
) {
    public static NotificationResponse from(NotificationHistory notificationHistory){
        return new NotificationResponse(
                notificationHistory.getNotificationId(),
                notificationHistory.getTitle(),
                notificationHistory.getBody(),
                formatDisplayDate(notificationHistory.getCreatedAt()),
                notificationHistory.isRead()
        );
    }

    public static String formatDisplayDate(LocalDateTime createdAt){
        LocalDate today = LocalDate.now();
        LocalDate createdDate = createdAt.toLocalDate();

        // 원시 타입으로, 0이 기본값
        long days = java.time.temporal.ChronoUnit.DAYS.between(createdDate, today);

        if(days <= 3){
            if(days == 0){
                return "0일 전";
            }
            return days + "일 전";
        }

        // 3일 이후의 값들은 날짜 출력
        return createdAt.format(DateTimeFormatter.ofPattern("MM.dd"));
    }
}
