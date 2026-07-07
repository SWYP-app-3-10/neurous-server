package com.example.server.domain.mission.service;

import com.example.server.domain.mission.entity.Mission;
import com.example.server.domain.mission.entity.vo.MissionType;
import com.example.server.domain.mission.repository.MissionRepository;
import com.example.server.domain.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class MissionProgressService {

    private final MissionRepository missionRepository;

    public void updateMissionProgress(User user, MissionType missionType) {
        missionRepository.findByUserAndMissionType(user, missionType)
                .ifPresent(mission -> {
                    mission.updateProgress();
                    if (mission.isCompleted() && mission.getMissionType().getNextMission() != null) {
                        missionRepository.findByUserAndMissionType(user, mission.getMissionType().getNextMission())
                                .ifPresent(Mission::unlock);
                    }
                });
    }
}
