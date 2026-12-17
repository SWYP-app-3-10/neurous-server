package com.example.server.domain.news.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

@Slf4j
@Component
@ConditionalOnProperty(name = "gcs.object-storage.provider", havingValue = "local")
@Profile("!test")
public class LocalObjectStorageClient implements ObjectStorageClient {

    private final Path rootDir;
    private final String publicBaseUrl;
    private final String prefix;

    public LocalObjectStorageClient(
            @Value("${local.storage.dir:./local-storage}") String dir,
            @Value("${local.storage.base-url:http://localhost:8080/local-storage}") String publicBaseUrl,
            @Value("${gcs.object-storage.prefix:news-images}") String prefix
    ) {
        this.rootDir = Paths.get(dir).toAbsolutePath().normalize();
        this.publicBaseUrl = publicBaseUrl.endsWith("/")
                ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1)
                : publicBaseUrl;
        this.prefix = prefix == null ? "" : prefix.trim();
        log.info("[local-storage] root={}, baseUrl={}", rootDir, this.publicBaseUrl);
    }

    @Override
    public boolean exists(String key) {
        return Files.exists(resolve(key));
    }

    @Override
    public String uploadPng(String key, byte[] pngBytes) {
        Path target = resolve(key);
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, pngBytes,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            log.info("[local-storage] saved {} ({} bytes)", target, pngBytes.length);
            return buildPublicUrl(key);
        } catch (IOException e) {
            throw new UncheckedIOException("local image save failed: " + target, e);
        }
    }

    @Override
    public String buildKey(String filename) {
        if (prefix.isEmpty()) return filename;
        return prefix.endsWith("/") ? prefix + filename : prefix + "/" + filename;
    }

    @Override
    public String buildPublicUrl(String key) {
        return publicBaseUrl + "/" + key.replace(" ", "%20");
    }

    /** key에 ../ 가 섞여도 rootDir 밖으로 나가지 못하게 막음 */
    private Path resolve(String key) {
        Path p = rootDir.resolve(key).normalize();
        if (!p.startsWith(rootDir)) {
            throw new IllegalArgumentException("invalid storage key: " + key);
        }
        return p;
    }
}