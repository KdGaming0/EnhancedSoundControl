package com.github.kdgaming0.enhancedsoundcontrol.menu;

import java.util.Locale;

/**
 * A parsed search query: case-insensitive words that must all appear in a sound's name or id, so
 * "creeper hurt" finds {@code minecraft:entity.creeper.hurt}. A blank query matches everything.
 */
public final class SoundSearch {

    private final String[] terms;

    private SoundSearch(String[] terms) {
        this.terms = terms;
    }

    public static SoundSearch parse(String query) {
        String trimmed = query.strip().toLowerCase(Locale.ROOT);
        return new SoundSearch(trimmed.isEmpty() ? new String[0] : trimmed.split("\\s+"));
    }

    /**
     * Lower-cases text the same way the query is, for {@link #matches(String)}.
     */
    public static String normalize(String text) {
        return text.toLowerCase(Locale.ROOT);
    }

    /**
     * @param normalizedText the text to search, already passed through {@link #normalize(String)}
     */
    public boolean matches(String normalizedText) {
        for (String term : terms) {
            if (!normalizedText.contains(term)) {
                return false;
            }
        }
        return true;
    }
}
