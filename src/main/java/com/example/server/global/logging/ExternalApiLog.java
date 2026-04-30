package com.example.server.global.logging;

import java.net.URI;

import org.slf4j.spi.LoggingEventBuilder;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class ExternalApiLog {

    private ExternalApiLog() {
    }

    /** status가 -1이면 응답을 받지 못한 경우(연결 실패, 타임아웃) */
    public static void result(String method, URI uri, int status, long tookMs, Throwable error) {
        boolean failed = error != null || status >= 400;
        LoggingEventBuilder event = failed ? log.atWarn() : log.atInfo();   // 최종 실패 여부는 호출한 쪽이 판단

        event.addKeyValue("api", uri.getHost())
                .addKeyValue("path", uri.getPath())   // 쿼리스트링은 검색어·키가 들어갈 수 있어 남기지 않음
                .addKeyValue("method", method)
                .addKeyValue("status", status)
                .addKeyValue("tookMs", tookMs)
                .addKeyValue("outcome", failed ? "fail" : "success");

        if (error != null) {
            event.log("[EXT-FAIL] {} {}{} ({}ms) error={}",
                    method, uri.getHost(), uri.getPath(), tookMs, error.getClass().getSimpleName());
        } else {
            event.log("[EXT] {} {}{} -> {} ({}ms)", method, uri.getHost(), uri.getPath(), status, tookMs);
        }
    }
}