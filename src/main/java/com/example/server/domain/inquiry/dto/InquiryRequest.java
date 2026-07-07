package com.example.server.domain.inquiry.dto;

public record InquiryRequest(
        String content,
        String replyEmail
) {
}
