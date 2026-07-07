package com.example.server.domain.content.service.command;

public enum ReadableContentLimitsInfo {
	FREE_READ_LIMIT(5);

	private final int limit;

	ReadableContentLimitsInfo(int limit) {
		this.limit = limit;
	}

	public int getLimit() {
		return limit;
	}

}
