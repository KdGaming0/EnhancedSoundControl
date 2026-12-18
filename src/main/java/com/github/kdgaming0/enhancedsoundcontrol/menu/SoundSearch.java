package com.github.kdgaming0.enhancedsoundcontrol.menu;

import java.util.Locale;

/**
 * A parsed search query: case-insensitive words that must all appear in a sound's name or id, so
 * "creeper hurt" finds {@code minecraft:entity.creeper.hurt}. A blank query matches everything.
 */
public final class SoundSearch {

    public static final SoundSearch EMPTY = new SoundSearch(new String[0]);

    private final String[] terms;

    private SoundSearch(String[] terms) {
        this.terms = terms;
    }

    public static SoundSearch parse(String query) {
        String trimmed = query.strip();
        if (trimmed.isEmpty()) {
            return EMPTY;
        }
        return new SoundSearch(trimmed.toLowerCase(Locale.ROOT).split("\\s+"));
    }

    public boolean isEmpty() {
        return terms.length == 0;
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
