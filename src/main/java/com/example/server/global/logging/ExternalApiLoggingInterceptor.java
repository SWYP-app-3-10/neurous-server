package com.example.server.global.logging;

import java.io.IOException;

import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;

public class ExternalApiLoggingInterceptor implements ClientHttpRequestInterceptor {

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body,
                                        ClientHttpRequestExecution execution) throws IOException {
        long startNs = System.nanoTime();
        try {
            ClientHttpResponse response = execution.execute(request, body);
            // 상태 코드만 읽고 body는 읽지 않는다 (토큰이 들어 있고, 읽으면 스트림이 소비됨)
            ExternalApiLog.result(request.getMethod().name(), request.getURI(),
                    response.getStatusCode().value(), elapsedMs(startNs), null);
            return response;
        } catch (IOException e) {
            ExternalApiLog.result(request.getMethod().name(), request.getURI(), -1, elapsedMs(startNs), e);
            throw e;
        }
    }

    private long elapsedMs(long startNs) {
        return (System.nanoTime() - startNs) / 1_000_000;
    }
}