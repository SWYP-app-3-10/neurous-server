package com.example.server.global.config;

import com.example.server.global.exception.message.ErrorMessage;
import com.example.server.global.exception.model.BadRequestException;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.io.FileInputStream;
import java.io.IOException;

@Configuration
@Profile("!test")
@ConditionalOnProperty(name = "gcs.object-storage.provider", havingValue = "gcs", matchIfMissing = true)
public class GcsConfig {

    @Bean
    public Storage gcsStorage() throws IOException {
        String path = System.getenv("GOOGLE_APPLICATION_CREDENTIALS");
        if (path == null || path.isBlank()) {
            throw new BadRequestException(ErrorMessage.NS_ENUM_VALUE_BAD_REQUEST);
        }

        GoogleCredentials credentials = GoogleCredentials.fromStream(new FileInputStream(path));

        return StorageOptions.newBuilder()
                .setCredentials(credentials)
                .build()
                .getService();
    }
}