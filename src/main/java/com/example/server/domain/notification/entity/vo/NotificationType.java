package com.example.server.domain.notification.entity.vo;

public enum NotificationType {
    NOTI_MORNING("오늘의 글 읽기로 하루를 시작해요","관심사에 딱 맞는 오늘의 글이 도착했어요"),
    NOTI_EVENING("글 읽기로 하루를 마무리해요","지금 읽기 좋은 글들이 준비되어 있어요");

    private final String title;
    private final String body;

    NotificationType(String title, String body){
        this.title = title;
        this.body=body;
    }

    public String getTitle() {
        return title;
    }

    public String getBody() {
        return body;
    }
}
