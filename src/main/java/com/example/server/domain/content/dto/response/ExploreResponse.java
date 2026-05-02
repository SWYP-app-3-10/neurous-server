package com.example.server.domain.content.dto.response;

import java.util.List;

import com.example.server.domain.reward.dto.response.RewardResultResponse;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ExploreResponse {

	private List<ContentResponse> contents;
}
