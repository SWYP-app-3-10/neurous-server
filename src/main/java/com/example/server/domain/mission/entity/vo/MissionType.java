package com.example.server.domain.mission.entity.vo;

import lombok.Getter;

@Getter
public enum MissionType {

	FIRST_READ(1, MissionCategory.READ, 1, "오늘 첫 읽기 완료하기"),
	SECOND_READ(2, MissionCategory.READ, 1, "오늘 한 번 더 읽기"),
	HOME_READ(3, MissionCategory.READ, 1, "홈 추천 글 1개 읽기"),
	QUIZ_PARTICIPATE(4, MissionCategory.QUIZ, 1, "퀴즈 1개 참여하기"),
	QUIZ_CORRECT(5, MissionCategory.QUIZ, 1, "퀴즈 1개 정답 맞추기");

	private final int sequence;
	private final MissionCategory category;
	private final int defaultGoalCount;
	private final String description;

	MissionType(int sequence, MissionCategory category, int defaultGoalCount, String description) {
		this.sequence = sequence;
		this.category = category;
		this.defaultGoalCount = defaultGoalCount;
		this.description = description;
	}

	/** 행동으로 미션 진행 판별 */
	public boolean accepts(MissionAction action) {
		return switch (this) {
			case FIRST_READ, SECOND_READ -> action.isRead();
			case HOME_READ               -> action == MissionAction.HOME_CONTENT_READ;
			case QUIZ_PARTICIPATE        -> action.isQuiz();
			case QUIZ_CORRECT            -> action == MissionAction.QUIZ_CORRECT;
		};
	}
}
