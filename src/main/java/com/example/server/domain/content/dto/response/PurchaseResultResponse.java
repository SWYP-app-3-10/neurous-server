package com.example.server.domain.content.dto.response;

import com.example.server.domain.content.service.command.PurchaseStatus;
import com.example.server.domain.reward.dto.response.RewardResultResponse;

public record PurchaseResultResponse(
        PurchaseStatus purchaseStatus,
        int usedPoint,                // 이번 요청으로 차감된 포인트 (이미 해금된 글이면 0)
        int totalPoint,               // 요청 처리가 모두 끝난 뒤의 최종 잔액
        RewardResultResponse reward   // 광고 해금으로 보상이 지급됐을 때만 값이 있음, 아니면 null
) {
    public static PurchaseResultResponse purchased(int usedPoint, int totalPoint, RewardResultResponse reward) {
        return new PurchaseResultResponse(PurchaseStatus.PURCHASED, usedPoint, totalPoint, reward);
    }

    public static PurchaseResultResponse alreadyOwned(int totalPoint) {
        return new PurchaseResultResponse(PurchaseStatus.ALREADY_OWNED, 0, totalPoint, null);
    }
}