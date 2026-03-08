package com.example.server.domain.mission.entity.vo;

import lombok.Getter;

@Getter
public enum MissionType {

	FIRST_READ(MissionCategory.READ, 1, "오늘 첫 읽기 완료하기"),
	SECOND_READ(MissionCategory.READ, 1, "오늘 한 번 더 읽기"),
	HOME_READ(MissionCategory.READ, 1, "홈 추천 글 1개 읽기"),
	QUIZ_PARTICIPATE(MissionCategory.QUIZ, 1, "퀴즈 1개 참여하기"),
	QUIZ_CORRECT(MissionCategory.QUIZ, 1, "퀴즈 1개 정답 맞추기");

	private final MissionCategory category;
	private final int defaultGoalCount;
	private final String description;

	MissionType(MissionCategory category, int defaultGoalCount, String description) {
		this.category = category;
		this.defaultGoalCount = defaultGoalCount;
		this.description = description;
	}

	public MissionType getNextMission() {
		return switch (this) {
			case FIRST_READ -> SECOND_READ;
			case SECOND_READ -> HOME_READ;
			case HOME_READ -> QUIZ_PARTICIPATE;
			case QUIZ_PARTICIPATE -> QUIZ_CORRECT;
			case QUIZ_CORRECT -> null;
		};
	}
}
