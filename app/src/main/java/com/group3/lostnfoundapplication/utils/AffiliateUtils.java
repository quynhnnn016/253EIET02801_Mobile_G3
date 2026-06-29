package com.group3.lostnfoundapplication.utils;

import com.group3.lostnfoundapplication.models.AffiliateProduct;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class AffiliateUtils {

    private static final Set<String> STOP_WORDS = new HashSet<>(Arrays.asList(
            "bị", "mất", "tìm", "thấy", "của", "ở", "tại", "và", "với", "cho", "cần", "đã", "này", "kia"
    ));

    /**
     * Extracts keywords from a post title for affiliate product search.
     * Logic: lowercase -> remove stop words -> filter words > 3 chars -> pick top 3 longest -> join by space.
     */
    public static String extractKeywords(String title) {
        if (title == null || title.isEmpty()) return "";

        // 1. Lowercase and split
        String[] words = title.toLowerCase().split("\\s+");
        List<String> filteredList = new ArrayList<>();

        // 2. Filter stop words and length > 3
        for (String word : words) {
            // Remove punctuation
            String cleanWord = word.replaceAll("[^a-zA-Z0-9àáạảãâầấnậẩẫăằắặẳẵèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹđ]", "");
            if (cleanWord.length() > 3 && !STOP_WORDS.contains(cleanWord)) {
                filteredList.add(cleanWord);
            }
        }

        if (filteredList.isEmpty()) return "";

        // 3. Sort by length descending to get the most "significant" words
        Collections.sort(filteredList, (a, b) -> Integer.compare(b.length(), a.length()));

        // 4. Take top 3
        int limit = Math.min(filteredList.size(), 3);
        List<String> topKeywords = filteredList.subList(0, limit);

        // 5. Join with space
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < topKeywords.size(); i++) {
            sb.append(topKeywords.get(i));
            if (i < topKeywords.size() - 1) sb.append(" ");
        }

        return sb.toString();
    }

    // ── Relevance sorting (Smart Suggest) ─────────────────────────────────────

    /**
     * Returns a new list sorted by relevance to {@code keyword}, highest first.
     *
     * <p>Score per product = (number of keyword tokens found in the product name
     * × 10) + (click_count × 0.1). The keyword string is the space-joined output
     * of {@link #extractKeywords(String)} (or a raw search box value); an empty
     * keyword degrades the ranking to "most clicked first".</p>
     */
    public static List<AffiliateProduct> sortByRelevance(List<AffiliateProduct> products,
                                                         String keyword) {
        List<AffiliateProduct> sorted = new ArrayList<>();
        if (products != null) sorted.addAll(products);

        final Set<String> tokens = tokenize(keyword);
        Collections.sort(sorted, (a, b) ->
                Double.compare(relevanceScore(b, tokens), relevanceScore(a, tokens)));
        return sorted;
    }

    /**
     * Picks the ids of the top {@code n} products from an already-relevance-sorted
     * list (skips null/empty ids). Used to flag which cards get the "⭐ Phù hợp"
     * badge. Returned as an insertion-ordered set for predictable iteration.
     */
    public static Set<String> topProductIds(List<AffiliateProduct> sortedProducts, int n) {
        Set<String> ids = new LinkedHashSet<>();
        if (sortedProducts == null || n <= 0) return ids;
        for (AffiliateProduct p : sortedProducts) {
            if (ids.size() >= n) break;
            String id = p != null ? p.getId() : null;
            if (id != null && !id.isEmpty()) ids.add(id);
        }
        return ids;
    }

    /** Relevance score: keyword_match_count × 10 + click_count × 0.1. */
    private static double relevanceScore(AffiliateProduct p, Set<String> tokens) {
        if (p == null) return 0;
        String name = p.getName() != null ? p.getName().toLowerCase(Locale.getDefault()) : "";
        int matchCount = 0;
        for (String token : tokens) {
            if (name.contains(token)) matchCount++;
        }
        return matchCount * 10.0 + p.getClickCount() * 0.1;
    }

    /** Lowercases and splits a keyword string into non-blank tokens. */
    private static Set<String> tokenize(String keyword) {
        Set<String> tokens = new HashSet<>();
        if (keyword == null) return tokens;
        for (String t : keyword.toLowerCase(Locale.getDefault()).split("\\s+")) {
            String trimmed = t.trim();
            if (!trimmed.isEmpty()) tokens.add(trimmed);
        }
        return tokens;
    }
}
