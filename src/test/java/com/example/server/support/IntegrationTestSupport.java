package com.example.server.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

// 통합 테스트 공통 설정 (H2 + test 프로필). 설정이 같으면 스프링 컨텍스트를 재사용해서 빠름
@SpringBootTest
@ActiveProfiles("test")
public abstract class IntegrationTestSupport {

    @MockitoBean
    private RedisTemplate<String, String> redisTemplate;
}