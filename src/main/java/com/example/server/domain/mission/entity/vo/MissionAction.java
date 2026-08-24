package com.example.server.domain.mission.entity.vo;

public enum MissionAction {
    CONTENT_READ,       // 글 읽기 (진입 경로 무관)
    HOME_CONTENT_READ,  // 홈에서 글 읽기
    QUIZ_SUBMIT,        // 퀴즈 제출 (오답 포함)
    QUIZ_CORRECT;       // 퀴즈 정답

    public boolean isRead() {
        return this == CONTENT_READ || this == HOME_CONTENT_READ;
    }

    public boolean isQuiz() {
        return this == QUIZ_SUBMIT || this == QUIZ_CORRECT;
    }
}
