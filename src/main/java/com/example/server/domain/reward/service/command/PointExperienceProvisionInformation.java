package com.example.server.domain.reward.service.command;

public final class PointExperienceProvisionInformation {

	private PointExperienceProvisionInformation() {
	}

	//퀴즈 정답
	public static final int CORRECT_ANSWER_POINT = 30;
	public static final int CORRECT_ANSWER_EXPERIENCE = 10;

	//퀴즈 오답
	public static final int WRONG_ANSWER_POINT = 15;
	public static final int WRONG_ANSWER_EXPERIENCE = 5;

	//컨텐츠 다 읽은 경우
	public static final int COMPLETE_READ_CONTENT_EXP = 15;

	//광고 시청시 받는 포인트
	public static final int WATCH_AD_REWARDS_POINT = 40;

	//컨텐츠 읽기 위한 포인트 * 차감
	public static final int NEED_READ_CONTENT_POINT = 25;

	//주간 출석 (연속 출석)
	public static final int ATTENDANCE_ALL_WEEK_POINT = 40;
	public static final int ATTENDANCE_ALL_WEEK_EXP = 5;

	//출석
	public static final int ATTENDANCE_ONE_DAY_POINT = 10;
	public static final int ATTENDANCE_ONE_DAY_EXP = 5;

	//개별 미션 달성
	public static final int MISSION_POINT = 10;
	public static final int MISSION_EXP = 5;

	//오늘의 미션 전체 달성 (추가 보너스)
	public static final int MISSION_ALL_POINT = 30;
	public static final int MISSION_ALL_EXP = 5;
}