package com.example.server.global.logging;

import java.util.Map;

import org.slf4j.MDC;
import org.springframework.boot.web.reactive.function.client.WebClientCustomizer;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.core.publisher.Mono;

@Component
public class ExternalApiLoggingCustomizer implements WebClientCustomizer {

    @Override
    public void customize(WebClient.Builder builder) {
        builder.filter(this::logExchange);
    }

    private Mono<ClientResponse> logExchange(ClientRequest request, ExchangeFunction next) {
        return Mono.defer(() -> {
            // 구독 시점(= .block()을 호출한 스레드)의 MDC를 복사해 둔다.
            // 응답 콜백은 Netty 스레드에서 실행되어 MDC가 비어 있기 때문.
            Map<String, String> callerMdc = MDC.getCopyOfContextMap();
            long startNs = System.nanoTime();

            return next.exchange(request)
                    .doOnNext(res -> withMdc(callerMdc, () -> ExternalApiLog.result(
                            request.method().name(), request.url(), res.statusCode().value(), elapsedMs(startNs), null)))
                    .doOnError(e -> withMdc(callerMdc, () -> ExternalApiLog.result(
                            request.method().name(), request.url(), -1, elapsedMs(startNs), e)));
        });
    }

    private static void withMdc(Map<String, String> context, Runnable action) {
        Map<String, String> previous = MDC.getCopyOfContextMap();
        if (context != null) {
            MDC.setContextMap(context);
        }
        try {
            action.run();
        } finally {
            if (previous != null) {
                MDC.setContextMap(previous);
            } else {
                MDC.clear();
            }
        }
    }

    private static long elapsedMs(long startNs) {
        return (System.nanoTime() - startNs) / 1_000_000;
    }
}