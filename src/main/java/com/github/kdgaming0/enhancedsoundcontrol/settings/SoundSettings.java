package com.github.kdgaming0.enhancedsoundcontrol.settings;

import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

/**
 * Immutable snapshot of every per-sound setting in every mode.
 */
public record SoundSettings(Map<SoundMode, SoundProfile> profiles) {

    public static final SoundSettings EMPTY = new SoundSettings(Map.of());

    public SoundSettings {
        profiles = Map.copyOf(profiles);
    }

    public SoundProfile profile(SoundMode mode) {
        return profiles.getOrDefault(mode, SoundProfile.EMPTY);
    }

    public SoundEntry entry(SoundMode mode, Identifier sound) {
        return profile(mode).get(sound);
    }

    /**
     * Stores the entry after dropping data that equals the mode baseline.
     */
    public SoundSettings withEntry(SoundMode mode, Identifier sound, SoundEntry entry) {
        return withProfile(mode, profile(mode).with(sound, entry.normalized(mode.baseline())));
    }

    /**
     * Empty profiles are never stored, so two snapshots with the same settings are always equal.
     */
    public SoundSettings withProfile(SoundMode mode, SoundProfile profile) {
        if (profile.equals(profile(mode))) {
            return this;
        }
        Map<SoundMode, SoundProfile> copy = new HashMap<>(profiles);
        if (profile.sounds().isEmpty()) {
            copy.remove(mode);
        } else {
            copy.put(mode, profile);
        }
        return new SoundSettings(copy);
    }

    /**
     * The value a sound plays with: the island override if there is one for {@code location},
     * otherwise the Everywhere value, otherwise the mode baseline. Called for every sound played, so it does not allocate.
     *
     * @param location the current island, or {@link SoundScope#EVERYWHERE} when not on a known SkyBlock island
     */
    public SoundTweak resolve(SoundMode mode, Identifier sound, SoundScope location) {
        SoundEntry entry = profile(mode).sounds().get(sound);
        if (entry == null) {
            return mode.baseline();
        }
        if (!location.isEverywhere()) {
            SoundTweak override = entry.islands().get(location.island());
            if (override != null) {
                return override;
            }
        }
        return entry.everywhere() != null ? entry.everywhere() : mode.baseline();
    }
}
