package com.example.server.domain.news.support;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** pipeline.py 의 2-gram TF 코사인 유사도 이식 */
public final class TextSimilarity {

    private TextSimilarity() {}

    public static double cosine(String a, String b) {
        Map<String, Double> va = tfVector(tokenize(a));
        Map<String, Double> vb = tfVector(tokenize(b));
        if (va.isEmpty() || vb.isEmpty()) return 0.0;

        Set<String> common = new HashSet<>(va.keySet());
        common.retainAll(vb.keySet());

        double dot = 0.0;
        for (String t : common) dot += va.get(t) * vb.get(t);

        double magA = magnitude(va);
        double magB = magnitude(vb);
        if (magA == 0 || magB == 0) return 0.0;

        return dot / (magA * magB);
    }

    /** 한국어 텍스트를 2-gram 음절 단위로 토크나이징 */
    private static List<String> tokenize(String text) {
        if (text == null) return List.of();
        String clean = text.replaceAll("[^\\p{L}\\p{N}]", "");
        if (clean.length() < 2) return clean.isEmpty() ? List.of() : List.of(clean);

        List<String> tokens = new java.util.ArrayList<>(clean.length() - 1);
        for (int i = 0; i < clean.length() - 1; i++) {
            tokens.add(clean.substring(i, i + 2));
        }
        return tokens;
    }

    private static Map<String, Double> tfVector(List<String> tokens) {
        Map<String, Integer> counts = new HashMap<>();
        for (String t : tokens) counts.merge(t, 1, Integer::sum);

        int total = tokens.isEmpty() ? 1 : tokens.size();
        Map<String, Double> vec = new HashMap<>(counts.size());
        counts.forEach((k, v) -> vec.put(k, v / (double) total));
        return vec;
    }

    private static double magnitude(Map<String, Double> vec) {
        double sum = 0.0;
        for (double v : vec.values()) sum += v * v;
        return Math.sqrt(sum);
    }
}