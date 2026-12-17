package com.example.server.domain.character.service;

import static org.assertj.core.api.Assertions.*;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.example.server.domain.reward.service.command.RewardType;
import com.example.server.support.IntegrationTestSupport;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;

class RewardStandardIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private CharacterService characterService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        // DB 에는 일부러 실제 지급값과 다른(옛날) 값을 넣어 둔다
        jdbcTemplate.update("INSERT INTO reward_info_data (reward_type, reward_description) VALUES (?, ?)",
                "경험치", "경험치 설명");
        jdbcTemplate.update("INSERT INTO reward_info_data (reward_type, reward_description) VALUES (?, ?)",
                "포인트", "포인트 설명");
        jdbcTemplate.update("INSERT INTO reward_data (reward_item, reward_point, reward_exp) VALUES (?, ?, ?)",
                "광고 시청", 60, 0);
        jdbcTemplate.update("INSERT INTO reward_data (reward_item, reward_point, reward_exp) VALUES (?, ?, ?)",
                "주간 출석", 30, 30);
    }

    @AfterEach
    void tearDown() {
        jdbcTemplate.update("DELETE FROM reward_data");
        jdbcTemplate.update("DELETE FROM reward_info_data");
    }

    @Test
    @DisplayName("보상 기준표의 값은 DB가 아니라 실제 지급에 쓰는 RewardType 에서 나온다")
    void rewardsComeFromRewardType() throws Exception {
        String json = toJson();

        List<Map<String, Object>> rewards = JsonPath.read(json, "$.rewards");
        assertThat(rewards).hasSize(RewardType.values().length);

        for (RewardType type : RewardType.values()) {
            List<Map<String, Object>> matched = JsonPath.read(json,
                    "$.rewards[?(@.type == '" + type.name() + "')]");
            assertThat(matched).as(type.name()).hasSize(1);
            assertThat(matched.get(0).get("point")).as(type.name() + " point").isEqualTo(type.getPoint());
            assertThat(matched.get(0).get("exp")).as(type.name() + " exp").isEqualTo(type.getExp());
        }
    }

    @Test
    @DisplayName("설명(경험치/포인트란?)은 reward_info_data 에서 그대로 내려준다")
    void descriptionsComeFromDb() throws Exception {
        String json = toJson();

        List<String> types = JsonPath.read(json, "$.descriptions[*].rewardType");
        assertThat(types).containsExactlyInAnyOrder("경험치", "포인트");
    }

    private String toJson() throws Exception {
        // 개선 전(List) / 개선 후(새 응답 객체) 모두 컴파일되도록 Object 로 받는다
        Object response = characterService.checkPointExpStandard();
        return objectMapper.writeValueAsString(response);
    }
}