package com.example.server.domain.reward.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.server.domain.reward.entity.RewardHistory;

public interface RewardHistoryRepository extends JpaRepository<RewardHistory, Long> {

	List<RewardHistory> findAllByUserIdOrderByCreatedAtDesc(Long userId);
}
