package com.example.server.global.exception.message;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SuccessMessageTest {

    @Test
    @DisplayName("성공 응답은 HTTP 200으로 나가므로 모든 성공 메시지의 status도 200이어야 한다")
    void allSuccessMessages_are200() {
        assertThat(SuccessMessage.values())
                .allSatisfy(message -> assertThat(message.getStatus())
                        .as("%s 의 status", message.name())
                        .isEqualTo(200));
    }
}