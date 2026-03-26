package com.example.server.domain.content.service.command;

public enum PurchaseStatus {
    PURCHASED,     // 이번 요청으로 해금됨
    ALREADY_OWNED  // 이미 해금된 글이라 차감, 보상 없이 끝남
}