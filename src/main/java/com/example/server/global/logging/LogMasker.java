package com.example.server.global.logging;

public final class LogMasker {

    private static final int DEFAULT_MAX_LENGTH = 500;

    private LogMasker() {
    }

    /** 외부 응답 body처럼 길이를 예측할 수 없는 값 */
    public static String truncate(String value) {
        if (value == null) {
            return null;
        }
        String oneLine = value.replaceAll("[\\r\\n]+", " ");   // 로그 한 줄이 여러 줄로 쪼개지는 것 방지
        return oneLine.length() <= DEFAULT_MAX_LENGTH ? oneLine
                : oneLine.substring(0, DEFAULT_MAX_LENGTH) + "...(truncated, len=" + oneLine.length() + ")";
    }

    /** abcdef@gmail.com -> ab****@gmail.com */
    public static String maskEmail(String email) {
        if (email == null || !email.contains("@")) {
            return "***";
        }
        int at = email.indexOf('@');
        String visible = email.substring(0, Math.min(2, at));
        return visible + "****" + email.substring(at);
    }
}