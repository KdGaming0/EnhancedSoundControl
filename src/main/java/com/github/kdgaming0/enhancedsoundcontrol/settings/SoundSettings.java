package com.github.kdgaming0.enhancedsoundcontrol.settings;

import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable snapshot of every per-sound setting in every mode.
 */
public final class SoundSettings {

    public static final SoundSettings EMPTY = new SoundSettings(Map.of());

    private final Map<SoundMode, SoundProfile> profiles;
    private final SoundProfile normal;
    private final SoundProfile silent;

    public SoundSettings(Map<SoundMode, SoundProfile> profiles) {
        this.profiles = Map.copyOf(profiles);
        this.normal = this.profiles.getOrDefault(SoundMode.NORMAL, SoundProfile.EMPTY);
        this.silent = this.profiles.getOrDefault(SoundMode.SILENT, SoundProfile.EMPTY);
    }

    public Map<SoundMode, SoundProfile> profiles() {
        return profiles;
    }

    public SoundProfile profile(SoundMode mode) {
        return mode == SoundMode.NORMAL ? normal : silent;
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
        Map<Identifier, SoundEntry> sounds = (mode == SoundMode.NORMAL ? normal : silent).sounds();
        if (sounds.isEmpty()) {
            return mode.baseline();
        }
        SoundEntry entry = sounds.get(sound);
        if (entry == null) {
            return mode.baseline();
        }
        if (!location.isEverywhere()) {
            Map<String, SoundTweak> islands = entry.islands();
            if (!islands.isEmpty()) {
                SoundTweak override = islands.get(location.island());
                if (override != null) {
                    return override;
                }
            }
        }
        SoundTweak everywhere = entry.everywhere();
        return everywhere != null ? everywhere : mode.baseline();
    }

    @Override
    public boolean equals(Object obj) {
        return this == obj || (obj instanceof SoundSettings other && profiles.equals(other.profiles));
    }

    @Override
    public int hashCode() {
        return Objects.hash(profiles);
    }

    @Override
    public String toString() {
        return "SoundSettings[profiles=" + profiles + "]";
    }
}
