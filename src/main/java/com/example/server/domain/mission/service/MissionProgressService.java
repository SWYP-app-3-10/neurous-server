package com.example.server.domain.mission.service;

import com.example.server.domain.mission.entity.Mission;
import com.example.server.domain.mission.entity.vo.MissionType;
import com.example.server.domain.mission.repository.MissionRepository;
import com.example.server.domain.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class MissionProgressService {

    private final MissionRepository missionRepository;

    /**
     * 유저의 '오늘' 미션 목록을 반환한다.
     * 유저 단위로 미션 수행 날짜 한 번에 초기화한다.
     */
    public List<Mission> getTodayMissions(User user) {
        LocalDate today = LocalDate.now();

        List<Mission> missions = missionRepository.findAllByUser(user);

        missions.stream()
                .filter(mission -> mission.needsDailyReset(today))
                .forEach(mission -> mission.resetForNewDay(today));

        return missions;
    }

    public void updateMissionProgress(User user, MissionType missionType) {
        List<Mission> missions = getTodayMissions(user);

        findByType(missions, missionType).ifPresent(mission -> {
            mission.updateProgress();
            if (mission.isCompleted() && mission.getMissionType().getNextMission() != null) {
                findByType(missions, mission.getMissionType().getNextMission())
                        .ifPresent(Mission::unlock);
            }
        });
    }

    private Optional<Mission> findByType(List<Mission> missions, MissionType type) {

        for (Mission mission : missions) {
            if (mission.getMissionType() == type) {
                return Optional.of(mission);
            }
        }
        return Optional.empty();
    }
}
