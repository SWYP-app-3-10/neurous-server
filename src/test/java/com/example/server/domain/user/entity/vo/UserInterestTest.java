package com.example.server.domain.user.entity.vo;

import static org.assertj.core.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class UserInterestTest {

    @Test
    @DisplayName("관심사는 DB enum 정렬(1→3→2)과 상관없이 우선순위 1→2→3 순서로 정렬된다")
    void sortByPriority() {
        // given: DB에서 ORDER BY priority로 조회했을 때의 순서 (알파벳순)
        List<UserInterest> interests = List.of(
                UserInterest.of(null, UserField.ECONOMY, Priority.ONE_ST_PLACE),
                UserInterest.of(null, UserField.LIFE_CULTURE, Priority.THIRD_RD_PLACE),
                UserInterest.of(null, UserField.IT_SCIENCE, Priority.TWO_ND_PLACE)
        );

        // when
        List<UserInterest> sorted = interests.stream()
                .sorted(UserInterest.BY_PRIORITY)
                .toList();

        // then
        assertThat(sorted)
                .extracting(UserInterest::getPriority)
                .containsExactly(Priority.ONE_ST_PLACE, Priority.TWO_ND_PLACE, Priority.THIRD_RD_PLACE);
        assertThat(sorted)
                .extracting(UserInterest::getInterest)
                .containsExactly(UserField.ECONOMY, UserField.IT_SCIENCE, UserField.LIFE_CULTURE);
    }
}