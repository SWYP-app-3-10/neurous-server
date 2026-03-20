package com.example.server.domain.content.dto.response;

import java.util.List;

import com.example.server.domain.reward.dto.response.RewardResultResponse;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ExploreResponse {

	private List<ContentResponse> contents;

	// 이번 요청에서 출석 보상이 지급됐을 때만 값이 있음, 아니면 null
	private RewardResultResponse attendanceReward;

}
