package com.example.server.domain.notification.repository;

import com.example.server.domain.notification.entity.FcmToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface NotificationRepository extends JpaRepository<FcmToken, Integer> {
    Optional<FcmToken> findByUserId(Long userId);
}
