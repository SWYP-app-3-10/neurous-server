package com.example.server.domain.notification.repository;

import com.example.server.domain.notification.entity.NotificationHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface NotificationHistoryRepository extends JpaRepository<NotificationHistory, Long> {
    List<NotificationHistory> findByUserIdAndCreatedAtGreaterThanEqualOrderByCreatedAtDesc(Long userId, LocalDateTime createdAt);
    Optional<NotificationHistory> findByUserIdAndNotificationId(Long userId, Long notificationId);
}
