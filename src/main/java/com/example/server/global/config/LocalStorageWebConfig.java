package com.example.server.global.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

@Configuration
@ConditionalOnProperty(name = "gcs.object-storage.provider", havingValue = "local")
public class LocalStorageWebConfig implements WebMvcConfigurer {

    @Value("${local.storage.dir:./local-storage}")
    private String dir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = Paths.get(dir).toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler("/local-storage/**")
                .addResourceLocations(location.endsWith("/") ? location : location + "/");
    }
}