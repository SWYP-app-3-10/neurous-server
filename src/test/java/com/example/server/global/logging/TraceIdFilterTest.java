package com.example.server.global.logging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.example.server.global.exception.message.ErrorMessage;
import com.example.server.global.security.jwt.JwtAuthenticationFilter;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

class TraceIdFilterTest {

    private final TraceIdFilter filter = new TraceIdFilter();

    // 로그 이벤트를 객체로 받아서 검사하기 위한 설정
    private final Logger filterLogger = (Logger) LoggerFactory.getLogger(TraceIdFilter.class);
    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
    private Level originalLevel;

    @BeforeEach
    void attachAppender() {
        originalLevel = filterLogger.getLevel();
        filterLogger.setLevel(Level.INFO);   // 테스트 설정(root WARN)과 관계없이 INFO까지 받음
        logs.start();
        filterLogger.addAppender(logs);
    }

    @AfterEach
    void detachAppender() {
        filterLogger.detachAppender(logs);
        filterLogger.setLevel(originalLevel);
        MDC.clear();
    }

    // ===== traceId 부여 =====

    @Test
    @DisplayName("요청 헤더가 없으면 traceId를 생성해 MDC와 응답 헤더에 넣는다")
    void generatesTraceId() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/test");
        MockHttpServletResponse res = new MockHttpServletResponse();
        AtomicReference<String> seenInChain = new AtomicReference<>();

        filter.doFilter(req, res, (rq, rs) -> seenInChain.set(MDC.get(MdcKeys.TRACE_ID)));

        assertThat(res.getHeader(TraceIdFilter.TRACE_ID_HEADER)).isNotBlank().isEqualTo(seenInChain.get());
    }

    @Test
    @DisplayName("형식이 올바른 X-Request-Id는 그대로 사용한다")
    void reusesValidHeader() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/test");
        req.addHeader(TraceIdFilter.TRACE_ID_HEADER, "client-abc-12345");
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilter(req, res, (rq, rs) -> { });

        assertThat(res.getHeader(TraceIdFilter.TRACE_ID_HEADER)).isEqualTo("client-abc-12345");
    }

    @Test
    @DisplayName("개행 등이 섞인 X-Request-Id는 무시하고 새로 생성한다 (로그 인젝션 방지)")
    void rejectsInvalidHeader() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/test");
        req.addHeader(TraceIdFilter.TRACE_ID_HEADER, "abc\n2026-01-01 ERROR fake");
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilter(req, res, (rq, rs) -> { });

        assertThat(res.getHeader(TraceIdFilter.TRACE_ID_HEADER)).doesNotContain("\n").hasSize(16);
    }

    @Test
    @DisplayName("체인에서 예외가 나도 MDC를 비운다 (스레드 재사용 시 섞임 방지)")
    void clearsMdcOnException() {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/test");
        MockHttpServletResponse res = new MockHttpServletResponse();

        assertThatThrownBy(() -> filter.doFilter(req, res, (rq, rs) -> {
            MDC.put(MdcKeys.USER_ID, "1");
            throw new IllegalStateException("boom");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(MDC.getCopyOfContextMap()).isNullOrEmpty();
    }

    // ===== 요청 로그 내용 =====

    @Test
    @DisplayName("요청 로그에 traceId(MDC)와 method·uri·status·tookMs(key-value)가 함께 남는다")
    void accessLogHasTraceIdAndFields() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/contents/12");
        req.addHeader(TraceIdFilter.TRACE_ID_HEADER, "client-abc-12345");
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilter(req, res, (rq, rs) -> ((MockHttpServletResponse) rs).setStatus(200));

        assertThat(logs.list).hasSize(1);
        ILoggingEvent event = logs.list.get(0);
        assertThat(event.getLevel()).isEqualTo(Level.INFO);
        assertThat(event.getFormattedMessage()).startsWith("[ACCESS] GET /api/contents/12 -> 200 (");
        // 로그를 남기는 시점에 MDC가 아직 살아 있었는지 (logAccess가 MDC.clear보다 먼저 실행되는지)
        assertThat(event.getMDCPropertyMap()).containsEntry(MdcKeys.TRACE_ID, "client-abc-12345");
        assertThat(event.getKeyValuePairs())
                .extracting(kv -> kv.key)
                .contains("method", "uri", "status", "tookMs");
    }

    @Test
    @DisplayName("응답 상태 코드에 따라 2xx는 INFO, 4xx는 WARN, 5xx는 ERROR로 남긴다")
    void logLevelByStatus() throws Exception {
        for (int status : new int[] {200, 404, 503}) {
            filter.doFilter(new MockHttpServletRequest("GET", "/api/test"), new MockHttpServletResponse(),
                    (rq, rs) -> ((MockHttpServletResponse) rs).setStatus(status));
        }

        assertThat(logs.list)
                .extracting(ILoggingEvent::getLevel, e -> keyValue(e, "status"))
                .containsExactly(
                        tuple(Level.INFO, 200),
                        tuple(Level.WARN, 404),
                        tuple(Level.ERROR, 503));
    }

    @Test
    @DisplayName("인증 실패 원인 코드를 authError로 요청 로그에 함께 남긴다")
    void accessLogHasAuthError() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/test");
        req.setAttribute(JwtAuthenticationFilter.AUTH_ERROR_ATTRIBUTE, ErrorMessage.EXPIRED_TOKEN);

        filter.doFilter(req, new MockHttpServletResponse(),
                (rq, rs) -> ((MockHttpServletResponse) rs).setStatus(401));

        ILoggingEvent event = logs.list.get(0);
        assertThat(event.getLevel()).isEqualTo(Level.WARN);
        assertThat(keyValue(event, "authError")).isEqualTo("AUTH1002");
    }

    @Test
    @DisplayName("/actuator 요청은 요청 로그를 남기지 않는다")
    void skipsActuator() throws Exception {
        filter.doFilter(new MockHttpServletRequest("GET", "/actuator/prometheus"),
                new MockHttpServletResponse(), (rq, rs) -> { });

        assertThat(logs.list).isEmpty();
    }

    private static Object keyValue(ILoggingEvent event, String key) {
        if (event.getKeyValuePairs() == null) {
            return null;
        }
        return event.getKeyValuePairs().stream()
                .filter(kv -> kv.key.equals(key))
                .findFirst()
                .map(kv -> kv.value)
                .orElse(null);
    }
}