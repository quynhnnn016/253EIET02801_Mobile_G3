package com.group3.lostnfoundapplication.utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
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
}
