package com.example.server.global.exception.message;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ErrorMessageTest {

    @Test
    @DisplayName("에러 코드는 서로 겹치지 않아야 한다")
    void errorCodes_areUnique() {
        Map<String, List<String>> duplicated = Arrays.stream(ErrorMessage.values())
                .collect(Collectors.groupingBy(ErrorMessage::getCode,
                        Collectors.mapping(ErrorMessage::name, Collectors.toList())))
                .entrySet().stream()
                .filter(entry -> entry.getValue().size() > 1)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

        assertThat(duplicated).as("같은 코드를 쓰는 상수").isEmpty();
    }
}