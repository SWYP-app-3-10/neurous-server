package com.example.server.domain.quiz.dto.response;

import com.example.server.domain.reward.dto.response.LevelUpInfo;
import com.example.server.domain.reward.dto.response.RewardResponse;

import com.example.server.domain.reward.dto.response.RewardResultResponse;
import lombok.Builder;

@Builder
public record QuizSubmitResponse(
	//퀴즈 관련 정보
	QuizResultResponse quizResultResponse,
	//포인트 * 보상 획득 정보
	RewardResponse rewardResponse,
	//레벨업 정보 * 레벨업이 없으면 Null
	LevelUpInfo userLevelInformation,
	//보상 지급 결과 (지급액, 지급 후 잔액, 현재 레벨, 레벨업 정보)
	RewardResultResponse reward,
	//다음 글 id * 없으면 null (다음 글 보기 버튼 비활성화)
	Long nextContentId
) {
}
