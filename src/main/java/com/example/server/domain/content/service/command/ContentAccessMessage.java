package com.example.server.domain.content.service.command;

public enum ContentAccessMessage {

	ACCESSTYPE_POINT_MESSAGE(
			"새로운 글을 읽으시겠어요?",
			"%d포인트가 사용돼요"
	),
	ACCESSTYPE_AD_MESSAGE(
			"광고를 보고 포인트 받으시겠어요?",
			"%d포인트를 받을 수 있어요"
	);

	private final String title;
	private final String messageTemplate;

	ContentAccessMessage(String title, String messageTemplate) {
		this.title = title;
		this.messageTemplate = messageTemplate;
	}

	public String getTitle() {
		return title;
	}

	public String formatMessage(int point) {
		return String.format(messageTemplate, point);
	}
}