package com.example.server.domain.notification.repository;

import com.example.server.domain.notification.entity.FcmToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NotificationRepository extends JpaRepository<FcmToken, Integer> {
    Optional<FcmToken> findByToken(String token);

    List<FcmToken> findAllByUserIdAndActiveTrue(Long userId);

    Optional<FcmToken> findByUserIdAndToken(Long userId, String token);
}
