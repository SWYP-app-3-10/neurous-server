package com.example.server.domain.reward.repository;

import java.time.LocalDateTime;
import java.util.List;

import com.example.server.domain.reward.entity.vo.HistoryMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.server.domain.reward.entity.RewardHistory;

public interface RewardHistoryRepository extends JpaRepository<RewardHistory, Long> {

	List<RewardHistory> findAllByUserIdOrderByCreatedAtDesc(Long userId);

	boolean existsByUserIdAndReasonAndCreatedAtGreaterThanEqual(Long userId, HistoryMessage reason, LocalDateTime from);
}
