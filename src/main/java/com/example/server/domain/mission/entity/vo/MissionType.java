package com.example.server.domain.mission.entity.vo;

import lombok.Getter;

@Getter
public enum MissionType {

	EXPLORE_READ(MissionCategory.READ, 1, "오늘 첫 학습 완료하기"),

	QUIZ_SOLVE(MissionCategory.QUIZ, 1, "글 1개 읽고 퀴즈 풀기"),

	HOME_READ(MissionCategory.READ, 1, "탐색에서 글 1개 읽기"),

	READ_CONTENT_CHECK(MissionCategory.QUIZ, 1, "퀴즈 1개 정답 맞추기"),

	EARN_POINT(MissionCategory.QUIZ, 2, "오늘 2회 학습 완료하기");

	private final MissionCategory category; // READ, QUIZ 등
	private final int defaultGoalCount;     // 기본 목표 개수 (1개, 3개 등)
	private final String description;

	MissionType(MissionCategory category, int defaultGoalCount, String description) {
		this.category = category;
		this.defaultGoalCount = defaultGoalCount;
		this.description = description;
	}
}
