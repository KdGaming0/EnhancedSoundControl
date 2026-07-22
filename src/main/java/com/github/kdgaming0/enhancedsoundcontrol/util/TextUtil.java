package com.github.kdgaming0.enhancedsoundcontrol.util;

/**
 * Shared string helpers.
 */
public final class TextUtil {

    private TextUtil() {
    }

    /**
     * "crystal_hollows" -> "Crystal Hollows". Returns "" when no words survive
     * the split, so callers pick their own fallback.
     */
    public static String titleCaseWords(String input, String splitRegex) {
        StringBuilder sb = new StringBuilder();
        for (String word : input.split(splitRegex)) {
            if (word.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return sb.toString();
    }
}
