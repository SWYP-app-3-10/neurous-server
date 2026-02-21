package com.example.server.domain.notification.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum NotificationMessage {
    MORNING("가벼운 글 읽기로 하루를 시작해요", "관심사에 딱 맞는 오늘의 글이 도착했어요"),
    EVENING("가볍게 하루를 마무리해요", "지금 읽을 수 있는 글들이 있어요");

    private final String title;
    private final String body;
}