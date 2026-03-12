package com.example.server.domain.mission.service;

import com.example.server.domain.mission.dto.response.MissionProgressResponse;
import com.example.server.domain.mission.entity.Mission;
import com.example.server.domain.mission.entity.vo.MissionAction;
import com.example.server.domain.mission.entity.vo.MissionType;
import com.example.server.domain.mission.repository.MissionRepository;
import com.example.server.domain.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class MissionProgressService {

    private static final Comparator<Mission> BY_SEQUENCE =
            Comparator.comparingInt(mission -> mission.getMissionType().getSequence());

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

    /**
     * 사용자 행동 1건을 기록한다.
     * 현재 열려 있는 미션 1개에만, 그 미션이 받는 행동일 때만 1칸 반영한다.
     * 이 호출로 미션이 완료되어 다음 미션이 열리더라도 다음 미션은 진행시키지 않는다.
     */
    public void record(User user, MissionAction action) {
        List<Mission> missions = getTodayMissions(user);

        findActiveMission(missions)
                .filter(mission -> mission.getMissionType().accepts(action))
                .ifPresent(Mission::increaseProgress);
    }

    /** 열려 있는 미션 = 순서상 아직 완료되지 않은 첫 번째 미션 */
    public Optional<Mission> findActiveMission(List<Mission> missions) {
        return missions.stream()
                .filter(mission -> !mission.isCompleted())
                .min(BY_SEQUENCE);
    }

    /** 미션 페이지 / 캐릭터 페이지 공용 응답 */
    public List<MissionProgressResponse> getTodayMissionProgresses(User user) {
        List<Mission> missions = getTodayMissions(user);

        MissionType activeType = findActiveMission(missions)
                .map(Mission::getMissionType)
                .orElse(null);

        return missions.stream()
                .sorted(BY_SEQUENCE)
                .map(mission -> MissionProgressResponse.from(
                        mission, mission.getMissionType() == activeType))
                .toList();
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
