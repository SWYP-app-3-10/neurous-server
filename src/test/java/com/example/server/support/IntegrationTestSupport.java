package com.example.server.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

// 통합 테스트 공통 설정 (MySQL + test 프로필). 설정이 같으면 스프링 컨텍스트를 재사용해서 빠름
@SpringBootTest
@ActiveProfiles("test")
public abstract class IntegrationTestSupport {
}