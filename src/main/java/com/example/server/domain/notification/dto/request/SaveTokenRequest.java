package com.example.server.domain.notification.dto.request;


import com.example.server.domain.notification.entity.FcmToken;

public record SaveTokenRequest(
        Long userId,
        String token,
        FcmToken.Platform platform
) {
}
