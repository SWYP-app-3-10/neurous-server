package com.example.server.domain.reward.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.example.server.domain.reward.dto.response.LevelUpResult;
import com.example.server.domain.reward.dto.response.RewardDetail;
import com.example.server.domain.reward.dto.response.RewardResultResponse;
import com.example.server.domain.reward.entity.RewardHistory;
import com.example.server.domain.reward.repository.RewardHistoryRepository;
import com.example.server.domain.reward.service.command.RewardType;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.entity.vo.CharacterLevel;
import com.example.server.global.storage.StorageConfig;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RewardService {

    private final RewardHistoryRepository rewardHistoryRepository;
    private final StorageConfig storageConfig;

    // 호출하는 쪽 트랜잭션에서 findByIdForUpdate로 락을 잡은 User를 넘겨야 함
    @Transactional(propagation = Propagation.MANDATORY)
    public RewardResultResponse grant(User user, List<RewardType> rewardTypes) {
        CharacterLevel before = user.getCharacterLevel();   // 변경: 저장된 레벨 기준

        List<RewardDetail> details = new ArrayList<>();
        for (RewardType type : rewardTypes) {
            user.addPointAndExp(type.getPoint(), type.getExp());
            rewardHistoryRepository.save(
                    RewardHistory.create(user, type.getPoint(), type.getExp(), type.getReason()));
            details.add(RewardDetail.from(type));
        }

        CharacterLevel after = user.getCharacterLevel();
        LevelUpResult levelUp = (before != after) ? toLevelUp(before, after, user) : null;

        return RewardResultResponse.of(details, user, levelUp);
    }

    private LevelUpResult toLevelUp(CharacterLevel before, CharacterLevel after, User user) {
        return LevelUpResult.of(
                before,
                after,
                storageConfig.getProfileUrl(user.getProfileImgFileName()),
                storageConfig.getCharacterUrl(after.name())
        );
    }
}