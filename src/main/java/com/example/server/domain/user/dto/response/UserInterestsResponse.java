package com.example.server.domain.user.dto.response;

import java.util.List;

import com.example.server.domain.user.entity.vo.UserInterest;

public record UserInterestsResponse(
	List<UserInterestResponse> interests
) {
	public static UserInterestsResponse from(List<UserInterest> interests) {
		return new UserInterestsResponse(
				interests.stream()
						.sorted(UserInterest.BY_PRIORITY)
						.map(UserInterestResponse::from)
						.toList()
		);
	}
}
