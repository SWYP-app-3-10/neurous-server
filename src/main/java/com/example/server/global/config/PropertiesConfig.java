package com.example.server.global.config;

import com.example.server.domain.news.dto.*;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({
        NewsCrawlingProperties.class,
        GeminiTextProperties.class,
        GeminiImageProperties.class,
        GcsObjectStorageProperties.class
})
public class PropertiesConfig {
}