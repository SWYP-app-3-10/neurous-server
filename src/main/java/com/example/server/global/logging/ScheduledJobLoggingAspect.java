package com.example.server.global.logging;

import java.util.UUID;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Aspect
@Component
public class ScheduledJobLoggingAspect {

    @Around("@annotation(org.springframework.scheduling.annotation.Scheduled)")
    public Object logScheduledJob(ProceedingJoinPoint joinPoint) throws Throwable {
        String jobName = joinPoint.getSignature().getDeclaringType().getSimpleName()
                + "." + joinPoint.getSignature().getName();

        MDC.put(MdcKeys.JOB_ID, "job-" + UUID.randomUUID().toString().substring(0, 8));
        MDC.put(MdcKeys.JOB_NAME, jobName);
        long startNs = System.nanoTime();
        log.info("[JOB-START] {}", jobName);

        try {
            Object result = joinPoint.proceed();
            long tookMs = elapsedMs(startNs);
            log.atInfo().addKeyValue("tookMs", tookMs).addKeyValue("outcome", "success")
                    .log("[JOB-END] {} ({}ms)", jobName, tookMs);
            return result;
        } catch (Throwable t) {
            long tookMs = elapsedMs(startNs);
            log.atError().addKeyValue("tookMs", tookMs).addKeyValue("outcome", "fail").setCause(t)
                    .log("[JOB-FAIL] {} ({}ms)", jobName, tookMs);
            throw t;
        } finally {
            MDC.clear();   // 스케줄러 스레드도 재사용됨
        }
    }

    private long elapsedMs(long startNs) {
        return (System.nanoTime() - startNs) / 1_000_000;
    }
}