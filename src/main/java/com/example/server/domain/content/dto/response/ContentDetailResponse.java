package com.example.server.domain.content.dto.response;

import java.time.LocalDate;

import com.example.server.domain.content.entity.Content;
import com.example.server.domain.content.entity.vo.ContentCategory;

import com.example.server.domain.reward.dto.response.RewardResultResponse;
import lombok.Builder;

@Builder
public record ContentDetailResponse(
		Long contentId,
		String title,
		String content,
		ContentCategory contentCategory,
		String categoryName,
		LocalDate contentDate,
		int hits,
		String imageUrl,
		RewardResultResponse reward,// 요청에서 읽기 보상이 지급됐을 때만 값이 있음, 아니면 null
		String source
) {
	public static ContentDetailResponse from(Content c) {
		return from(c, null);
	}

	public static ContentDetailResponse from(Content c, RewardResultResponse reward) {
		return ContentDetailResponse.builder()
				.contentId(c.getContentId())
				.title(c.getTitle())
				.content(c.getContent())
				.contentCategory(c.getContentCategory())
				.categoryName(c.getContentCategory().getDescription()) // "정치", "경제" 등
				.contentDate(c.getContentDate().toLocalDate())
				.hits(c.getHits())
				.imageUrl(c.getImageUrl())
				.reward(reward)
				.source(c.getSource())
				.build();
	}
}
