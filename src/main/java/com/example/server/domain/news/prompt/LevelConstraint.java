package com.example.server.domain.news.prompt;

import com.example.server.domain.content.entity.vo.ContentLevel;

public enum LevelConstraint {

    BEGINNER(ContentLevel.BEGINNER, 150, 250, 1, 1, 3, 5, 768, """
            [초급 제약]
            - 분량: 150–250자 (공백 제외)
            - 문단: 1개
            - 문장: 3~5문장
            - 읽기 시간: 약 1분
            - 어려운 용어는 쉬운 말로 풀어서 쓰세요."""),

    INTERMEDIATE(ContentLevel.INTERMEDIATE, 300, 500, 2, 2, 6, 10, 1536, """
            [중급 제약]
            - 분량: 300–500자 (공백 제외)
            - 문단: 2개 (문단은 빈 줄로 구분)
            - 문장: 6~10문장
            - 읽기 시간: 약 2분"""),

    ADVANCED(ContentLevel.ADVANCED, 600, 900, 3, 3, 12, 18, 2560, """
            [고급 제약]
            - 분량: 600–900자 (공백 제외)
            - 문단: 3개 (문단은 빈 줄로 구분)
            - 문장: 12~18문장
            - 읽기 시간: 약 4분
            - 배경지식과 맥락을 충분히 담으세요.""");

    private final ContentLevel level;
    private final int minChars, maxChars;
    private final int minParagraphs, maxParagraphs;
    private final int minSentences, maxSentences;
    private final int maxOutputTokens;
    private final String description;

    LevelConstraint(ContentLevel level, int minChars, int maxChars,
                    int minParagraphs, int maxParagraphs,
                    int minSentences, int maxSentences,
                    int maxOutputTokens, String description) {
        this.level = level;
        this.minChars = minChars;
        this.maxChars = maxChars;
        this.minParagraphs = minParagraphs;
        this.maxParagraphs = maxParagraphs;
        this.minSentences = minSentences;
        this.maxSentences = maxSentences;
        this.maxOutputTokens = maxOutputTokens;
        this.description = description;
    }

    public static LevelConstraint of(ContentLevel level) {
        return valueOf(level.name());
    }

    public ContentLevel level() { return level; }
    public String description() { return description; }
    public int maxOutputTokens() { return maxOutputTokens; }

    /** calc_stats + check_constraints 이식 */
    public boolean matches(String text) {
        if (text == null || text.isBlank()) return false;
        String t = text.trim();

        int chars = t.replaceAll("[\\s]", "").length();
        int paragraphs = (int) java.util.Arrays.stream(t.split("\\n\\s*\\n"))
                .filter(p -> !p.isBlank()).count();
        int sentences = (int) java.util.Arrays.stream(
                        t.replace("?", ".").replace("!", ".").split("\\."))
                .filter(s -> !s.isBlank()).count();

        return chars >= minChars && chars <= maxChars
                && paragraphs >= minParagraphs && paragraphs <= maxParagraphs
                && sentences >= minSentences && sentences <= maxSentences;
    }
}