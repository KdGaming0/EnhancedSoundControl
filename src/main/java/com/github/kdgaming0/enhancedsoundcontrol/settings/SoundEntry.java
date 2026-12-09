package com.github.kdgaming0.enhancedsoundcontrol.settings;

import java.util.HashMap;
import java.util.Map;

/**
 * All settings of one sound in one mode.
 *
 * @param everywhere the Everywhere value, or {@code null} when the sound uses the mode baseline outside its island overrides
 * @param islands    island key to override
 */
public record SoundEntry(SoundTweak everywhere, Map<String, SoundTweak> islands) {

    public static final SoundEntry EMPTY = new SoundEntry(null, Map.of());

    public SoundEntry {
        islands = Map.copyOf(islands);
    }

    /**
     * The value stored for the scope, or {@code null} if that scope has none.
     */
    public SoundTweak get(SoundScope scope) {
        return scope.isEverywhere() ? everywhere : islands.get(scope.island());
    }

    public SoundEntry with(SoundScope scope, SoundTweak tweak) {
        if (scope.isEverywhere()) {
            return new SoundEntry(tweak, islands);
        }
        Map<String, SoundTweak> copy = new HashMap<>(islands);
        copy.put(scope.island(), tweak);
        return new SoundEntry(everywhere, copy);
    }

    public SoundEntry without(SoundScope scope) {
        if (scope.isEverywhere()) {
            return new SoundEntry(null, islands);
        }
        if (!islands.containsKey(scope.island())) {
            return this;
        }
        Map<String, SoundTweak> copy = new HashMap<>(islands);
        copy.remove(scope.island());
        return new SoundEntry(everywhere, copy);
    }

    /**
     * Drops an Everywhere value that equals the baseline. Island overrides are kept on purpose:
     * they exist until the user removes them, even when they match Everywhere.
     */
    public SoundEntry normalized(SoundTweak baseline) {
        return baseline.equals(everywhere) ? new SoundEntry(null, islands) : this;
    }

    public boolean isEmpty() {
        return everywhere == null && islands.isEmpty();
    }
}
