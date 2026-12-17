package com.example.server.domain.content.dto.response;

import java.time.LocalDate;

import com.example.server.domain.content.entity.Content;
import com.example.server.domain.content.entity.vo.ContentCategory;

import com.example.server.domain.reward.dto.response.RewardResultResponse;
import io.swagger.v3.oas.annotations.media.Schema;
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
		@Schema(description = "출처 언론사명 (예: 연합뉴스), 없으면 null", nullable = true)
		String source,
		@Schema(description = "다음 글 id. 없으면 null (다음 글 보기 버튼 비활성화)", nullable = true)
		Long nextContentId,

		RewardResultResponse reward // 요청에서 읽기 보상이 지급됐을 때만 값이 있음, 아니면 null
) {
	public static ContentDetailResponse from(Content c) {
		return from(c, null, null);
	}

	public static ContentDetailResponse from(Content c, RewardResultResponse reward, Long nextContentId) {
		return ContentDetailResponse.builder()
				.contentId(c.getContentId())
				.title(c.getTitle())
				.content(c.getContent())
				.contentCategory(c.getContentCategory())
				.categoryName(c.getContentCategory().getDescription()) // "정치", "경제" 등
				.contentDate(c.getContentDate().toLocalDate())
				.hits(c.getHits())
				.imageUrl(c.getImageUrl())
				.source(c.getSource())
				.nextContentId(nextContentId)
				.reward(reward)
				.build();
	}
}
