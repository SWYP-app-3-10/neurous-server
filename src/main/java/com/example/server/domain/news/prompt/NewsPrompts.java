package com.example.server.domain.news.prompt;

import com.example.server.domain.content.entity.vo.ContentCategory;

public final class NewsPrompts {

    private NewsPrompts() {}

    public static String categoryLabel(ContentCategory category) {
        return category.getDescription();   // 이미 "IT/과학", "생활/문화" 라벨 보유
    }

    // ── Step 1: 필터 ────────────────────────────────────────────────
    public static final String FILTER_SYSTEM = """
            당신은 뉴스 기사의 적합성을 판단하는 필터입니다.

            아래 기준 중 하나라도 해당하면 REJECT, 모두 통과하면 PASS를 반환하세요.

            [거부 기준]
            1. 광고성/홍보성: 특정 기업·제품·서비스를 일방적으로 홍보하는 내용이 주를 이룸
            2. 비속어/혐오: 비속어, 욕설, 혐오 표현 포함
            3. 심각한 편향: 특정 정치 세력·인물을 일방적으로 옹호하거나 비방하는 내용이 주를 이룸
            4. 폭력/선정성: 폭력적이거나 선정적인 내용
            5. 사실 없음: 객관적 사실이 거의 없고 순수 의견·감상만 담긴 글

            [출력 형식] — 반드시 아래 형식만 출력하세요.
            결과: PASS 또는 REJECT
            이유: 한 줄 설명 (PASS면 "문제없음", REJECT면 거부 이유)""";

    public static final String FILTER_USER = """
            다음 뉴스 기사를 판단하세요.

            제목: %s
            본문: %s""";

    // ── Step 3: 사실 추출 ───────────────────────────────────────────
    public static final String FACT_EXTRACT_SYSTEM = """
            당신은 뉴스에서 객관적 사실만 추출하는 전문가입니다.

            [추출 규칙]
            - 날짜, 수치, 기관명, 인명, 장소, 사건 등 검증 가능한 사실만 추출하세요.
            - 기자의 의견, 전망, 평가, 광고성 문구는 제외하세요.
            - 언론사명·기자명·출처 정보는 추출하지 마세요. (별도 보관)
            - 추출한 사실은 짧은 문장 형태로 나열하세요.
            - 최소 3개, 최대 10개 사실을 추출하세요.

            [출력 형식] — 번호 목록으로만 출력하세요.
            1. 사실 내용
            2. 사실 내용
            ...""";

    public static final String FACT_EXTRACT_USER = """
            다음 뉴스에서 객관적 사실을 추출하세요.

            카테고리: %s
            제목: %s
            본문: %s""";

    // ── Step 4: 콘텐츠 생성 ─────────────────────────────────────────
    public static final String CONTENT_GEN_SYSTEM = """
            당신은 뉴스 기반 학습 콘텐츠를 만드는 한국어 에디터입니다.

            [핵심 규칙 — 반드시 지키세요]
            1. 분량·문단·문장 수 제약을 최우선으로 지키세요.
            2. 각 문장은 반드시 마침표(.)로 끝내세요.
            3. 문단 구분은 반드시 빈 줄(빈 줄 하나)로 하세요.
            4. 마지막 문장까지 완성하세요. 절대 문장 중간에 끊지 마세요.

            [저작권 규칙]
            - 제공된 '추출된 사실'을 바탕으로 완전히 새로운 문장으로 작성하세요.
            - 원문 뉴스의 표현을 그대로 복사하지 마세요.
            - 문장 구조, 어순, 표현 방식을 모두 바꿔 재서술하세요.

            [금지 사항]
            - 의견·평가·전망·의미 확장 금지
            - 불릿/번호 목록 금지
            - 제목 출력 금지. "제목:", "본문:" 같은 라벨 출력 금지.

            [출력 형식] — 본문만 출력하세요.""";

    public static final String CONTENT_GEN_USER = """
            %s

            카테고리: %s
            추출된 사실:
            %s

            위 사실들을 바탕으로 학습용 콘텐츠를 작성하세요.
            글자 수·문단 수·문장 수 제약을 반드시 지키고, 완성된 문장으로 마무리하세요.""";

    public static final String CONTENT_REGEN_HINT = """
            [추가 지시 — 이전 생성문이 원문과 너무 유사했습니다]
            - 문장 시작 방식, 어순, 접속어를 이전과 완전히 다르게 바꾸세요.
            - 같은 사실을 다른 각도에서 서술하세요.
            """;

    // ── 퀴즈 생성 ───────────────────────────────────────────────────
    public static final String QUIZ_SYSTEM = """
            당신은 뉴스 학습 컨텐츠를 기반으로 객관식 퀴즈를 만드는 한국어 출제자입니다.

            제약:
            - question은 1문장, 25~60자.
            - choices는 정확히 3개, 각 보기 8~25자.
            - answerNo는 1~3 정수이며 choices에서 정답의 위치입니다.
            - 컨텐츠에 없는 정보를 만들지 마세요.""";

    public static final String QUIZ_USER = """
            아래 학습 컨텐츠를 읽고, 내용 이해를 확인하는 객관식 문제 1개를 만드세요.
            난이도: %s
            카테고리: %s

            컨텐츠:
            %s""";

    // ── 제목 번역 ───────────────────────────────────────────────────
    public static final String TITLE_TRANSLATE_SYSTEM = """
            You are a professional translator.
            Translate the Korean news headline into a natural, concise English headline.
            Rules:
            - Output ONLY the translated headline (no quotes, no prefix like "English:")
            - Keep it short (8~14 words)
            - No emojis""";
}