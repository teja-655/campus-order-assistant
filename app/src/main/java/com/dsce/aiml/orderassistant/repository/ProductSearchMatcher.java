package com.dsce.aiml.orderassistant.repository;

import com.dsce.aiml.orderassistant.model.Product;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Shared token, synonym, and fuzzy typo-tolerant matcher for catalog search.
 */
public final class ProductSearchMatcher {
    private static final Map<String, String> SYNONYMS;

    static {
        Map<String, String> map = new HashMap<>();
        map.put("calc", "calculator");
        map.put("calci", "calculator");
        map.put("scientific", "calculator");
        map.put("bag", "tote");
        map.put("carry", "tote");
        map.put("pen", "gel");
        map.put("pens", "gel");
        map.put("flask", "bottle");
        map.put("drink", "bottle");
        map.put("charger", "power");
        map.put("battery", "power");
        map.put("powerbank", "power");
        map.put("cap", "cap");
        map.put("hat", "cap");
        map.put("sweater", "hoodie");
        map.put("jacket", "hoodie");
        map.put("book", "books");
        map.put("coding", "dsa");
        map.put("algorithm", "dsa");
        map.put("algorithms", "dsa");
        map.put("flowchart", "graph");
        map.put("pad", "graph");
        map.put("stand", "stand");
        map.put("adapter", "hub");
        map.put("dongle", "hub");
        SYNONYMS = Collections.unmodifiableMap(map);
    }

    private ProductSearchMatcher() {
    }

    public static boolean matches(Product product, String query) {
        if (query == null || query.trim().isEmpty()) {
            return true;
        }
        String searchable = (product.getId() + " " + product.getName() + " "
                + product.getCategory() + " " + product.getDescription())
                .toLowerCase(Locale.ROOT);
        String[] searchableWords = searchable.replaceAll("[^a-z0-9]+", " ").trim().split("\\s+");

        String[] tokens = query.trim().toLowerCase(Locale.ROOT).split("\\s+");
        for (String rawToken : tokens) {
            if (rawToken.isEmpty()) {
                continue;
            }
            if (!matchesSingleToken(rawToken, searchable, searchableWords)) {
                return false;
            }
        }
        return true;
    }

    private static boolean matchesSingleToken(String rawToken, String searchable, String[] searchableWords) {
        String singular = (rawToken.length() > 3 && rawToken.endsWith("s"))
                ? rawToken.substring(0, rawToken.length() - 1)
                : rawToken;
        String synonym = SYNONYMS.get(rawToken);
        if (synonym == null) {
            synonym = SYNONYMS.get(singular);
        }

        if (searchable.contains(rawToken) || searchable.contains(singular)) {
            return true;
        }
        if (synonym != null && searchable.contains(synonym)) {
            return true;
        }

        // Fuzzy typo tolerance for alphabetic words only (e.g., "notbook" -> "notebook", never "p103" -> "p101")
        if (rawToken.length() >= 4 && rawToken.matches("[a-z]+")) {
            int maxDist = rawToken.length() >= 7 ? 2 : 1;
            for (String word : searchableWords) {
                if (word.matches("[a-z]+")
                        && Math.abs(word.length() - rawToken.length()) <= maxDist
                        && levenshtein(rawToken, word) <= maxDist) {
                    return true;
                }
            }
        }
        return false;
    }

    public static int levenshtein(String a, String b) {
        int[] prev = new int[b.length() + 1];
        int[] curr = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            curr[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                curr[j] = Math.min(
                        Math.min(curr[j - 1] + 1, prev[j] + 1),
                        prev[j - 1] + cost);
            }
            int[] tmp = prev;
            prev = curr;
            curr = tmp;
        }
        return prev[b.length()];
    }
}
