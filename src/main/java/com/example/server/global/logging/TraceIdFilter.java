package com.example.server.global.logging;

import java.io.IOException;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import com.example.server.global.exception.message.ErrorMessage;
import com.example.server.global.security.jwt.JwtAuthenticationFilter;
import org.slf4j.MDC;
import org.slf4j.spi.LoggingEventBuilder;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)   // Security 필터 체인(-100)보다 먼저 실행
public class TraceIdFilter extends OncePerRequestFilter {

    public static final String TRACE_ID_HEADER = "X-Request-Id";

    // 외부에서 들어온 값은 로그 인젝션(개행 등)을 막기 위해 형식을 검증한 뒤에만 사용
    private static final Pattern VALID_TRACE_ID = Pattern.compile("^[A-Za-z0-9-]{8,64}$");

    // 모니터링/문서 요청은 노이즈라서 요청 로그에서 제외 (traceId는 그대로 부여)
    private static final List<String> SKIP_ACCESS_LOG_PREFIXES =
            List.of("/actuator", "/swagger", "/v3/api-docs", "/favicon.ico");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        String traceId = resolveTraceId(request);
        MDC.put(MdcKeys.TRACE_ID, traceId);
        response.setHeader(TRACE_ID_HEADER, traceId);

        long startNs = System.nanoTime();
        Throwable failure = null;
        try {
            chain.doFilter(request, response);
        } catch (IOException | ServletException | RuntimeException e) {
            failure = e;
            throw e;
        } finally {
            if (shouldLogAccess(request)) {
                logAccess(request, response, elapsedMs(startNs), failure);
            }
            MDC.clear();   // 톰캣 스레드는 재사용되므로 반드시 비워야 다음 요청에 섞이지 않음
        }
    }

    private String resolveTraceId(HttpServletRequest request) {
        String incoming = request.getHeader(TRACE_ID_HEADER);
        if (incoming != null && VALID_TRACE_ID.matcher(incoming).matches()) {
            return incoming;
        }
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }

    private boolean shouldLogAccess(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return SKIP_ACCESS_LOG_PREFIXES.stream().noneMatch(uri::startsWith);
    }

    private void logAccess(HttpServletRequest request, HttpServletResponse response,
                           long tookMs, Throwable failure) {

        // 필터 밖으로 예외가 던져지면 아직 status가 200일 수 있으므로 500으로 간주
        int status = failure != null ? HttpServletResponse.SC_INTERNAL_SERVER_ERROR : response.getStatus();

        LoggingEventBuilder event;
        if (status >= 500) {
            event = log.atError();
        } else if (status >= 400) {
            event = log.atWarn();
        } else {
            event = log.atInfo();
        }

        Object authError = request.getAttribute(JwtAuthenticationFilter.AUTH_ERROR_ATTRIBUTE);
        if (authError instanceof ErrorMessage em) {
            event = event.addKeyValue("authError", em.getCode());   // AUTH1001(위조) / AUTH1002(만료)
        }

        // 스택 트레이스는 GlobalExceptionHandler가 이미 남기므로 여기서는 한 줄 요약만 남김
        event.addKeyValue("method", request.getMethod())
                .addKeyValue("uri", request.getRequestURI())
                .addKeyValue("status", status)
                .addKeyValue("tookMs", tookMs)
                .log("[ACCESS] {} {} -> {} ({}ms)", request.getMethod(), request.getRequestURI(), status, tookMs);
    }

    private long elapsedMs(long startNs) {
        return (System.nanoTime() - startNs) / 1_000_000;
    }
}