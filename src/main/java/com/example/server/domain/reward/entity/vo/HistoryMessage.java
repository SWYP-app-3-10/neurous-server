package com.example.server.domain.reward.entity.vo;

// 보상 내역 문구. 지급 포인트/경험치는 RewardType 참고
public enum HistoryMessage {

	MISSION_ACCOMPLISHED_TODAY("오늘의 미션을 달성했어요"),
	MISSION_ALL_ACCOMPLISHED_TODAY("오늘의 미션을 모두 달성했어요"),
	READ_THE_CONTENT("글을 읽었어요"),
	QUIZ_ANSWERS("퀴즈를 맞혔어요"),
	QUIZ_CHALLENGE("퀴즈에 도전했어요"),
	ATTENDANCE_COMPLETED_TODAY("오늘 출석을 완료했어요"),
	ATTENDANCE_COMPLETED_THIS_WEEK("이번 주 출석을 완료했어요"),
	WATCH_ADS_COMPLETED("광고 시청했어요");

	private final String message;

	HistoryMessage(String message) {
		this.message = message;
	}

	public String getMessage() {
		return message;
	}
}