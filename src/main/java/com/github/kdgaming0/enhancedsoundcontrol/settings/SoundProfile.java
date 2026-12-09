package com.github.kdgaming0.enhancedsoundcontrol.settings;

import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

/**
 * The sound list of one mode. Only sounds with at least one setting are stored.
 */
public record SoundProfile(Map<Identifier, SoundEntry> sounds) {

    public static final SoundProfile EMPTY = new SoundProfile(Map.of());

    public SoundProfile {
        sounds = Map.copyOf(sounds);
    }

    public SoundEntry get(Identifier sound) {
        return sounds.getOrDefault(sound, SoundEntry.EMPTY);
    }

    /**
     * Stores the entry, or removes the sound when the entry is empty.
     */
    public SoundProfile with(Identifier sound, SoundEntry entry) {
        if (entry.isEmpty() && !sounds.containsKey(sound)) {
            return this;
        }
        Map<Identifier, SoundEntry> copy = new HashMap<>(sounds);
        if (entry.isEmpty()) {
            copy.remove(sound);
        } else {
            copy.put(sound, entry);
        }
        return new SoundProfile(copy);
    }
}
