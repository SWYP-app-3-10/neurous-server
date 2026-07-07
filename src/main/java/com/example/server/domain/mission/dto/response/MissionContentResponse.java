package com.example.server.domain.mission.dto.response;

import java.time.LocalDate;

public record MissionContentResponse(
		Long contentId,
		String contentTitle,
		String contentImg,
		String contentCategory,
		LocalDate contentDate,
		int minimumStayTime,
		int readingTime
) {
}
