package com.example.server.domain.mission.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.example.server.domain.content.service.HomeRecommendationFinder;
import com.example.server.domain.mission.entity.Mission;
import com.example.server.domain.mission.entity.vo.MissionType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.server.domain.content.entity.vo.ContentLevel;
import com.example.server.domain.content.repository.ContentRepository;
import com.example.server.domain.mission.dto.response.MissionContentResponse;
import com.example.server.domain.mission.dto.response.MissionProgressResponse;
import com.example.server.domain.mission.dto.response.MissionResponse;
import com.example.server.domain.mission.repository.MissionRepository;
import com.example.server.domain.user.entity.User;
import com.example.server.domain.user.entity.vo.UserInterest;
import com.example.server.domain.user.repository.UserRepository;
import com.example.server.global.exception.message.ErrorMessage;
import com.example.server.global.exception.model.NotFoundException;

import lombok.RequiredArgsConstructor;

import static java.util.stream.Collectors.toSet;

@Service
@Transactional
@RequiredArgsConstructor
public class MissionService {

	private final UserRepository userRepository;
	private final ContentRepository contentRepository;
	private final MissionRepository missionRepository;
	private final MissionProgressService missionProgressService;
	private final HomeRecommendationFinder homeRecommendationFinder;

	public MissionResponse loadMissionPage(Long userId) {
		User user = findByUserId(userId);

		ensureMissionsExist(user);

		// 유저 맞춤 콘텐츠 추출
		List<MissionContentResponse> contents = findMissionContent(userId);

		// 미션 진행 상태 조회
		List<MissionProgressResponse> progresses =
				missionProgressService.getTodayMissionProgresses(user);

		return MissionResponse.of(contents, progresses);
	}

	public List<MissionContentResponse> findMissionContent(Long userId) {
		User user = findByUserId(userId);
		List<UserInterest> interests = findUserInterestById(userId);
		ContentLevel userLevel = ContentLevel.from(user.getLevel().name()); // 유저 레벨 변환

		return homeRecommendationFinder.find(userId, userLevel, interests).stream()
				.map(c -> {
					int readingTime = Math.max(1, (int)Math.ceil(c.getContent().length() / 250.0));
					return new MissionContentResponse(
							c.getContentId(),
							c.getTitle(),
							c.getImageUrl(),
							c.getContentCategory().name(),
							c.getCreatedAt().toLocalDate(),
							c.getContentLevel().getMinimumStayTime(),
							readingTime
					);
				}).toList();
	}

	public User findByUserId(Long userId) {
		return userRepository.findById(userId)
			.orElseThrow(() -> new NotFoundException(ErrorMessage.USER_NOT_FOUND));
	}

	public List<UserInterest> findUserInterestById(Long userId) {
		return userRepository.findInterestsOrderByPriority(userId);
	}

	private void ensureMissionsExist(User user) {

		LocalDate today = LocalDate.now();

		List<Mission> existing = missionRepository.findAllByUser(user);
		Set<MissionType> existingTypes = existing.stream()
				.map(Mission::getMissionType)
				.collect(toSet());

		List<Mission> toCreate = new ArrayList<>();
		for (MissionType type : MissionType.values()) {
			if (!existingTypes.contains(type)) {
				toCreate.add(Mission.create(user, type, type.getDefaultGoalCount(), today));
			}
		}

		if (!toCreate.isEmpty()) {
			missionRepository.saveAll(toCreate);
		}
	}
}
