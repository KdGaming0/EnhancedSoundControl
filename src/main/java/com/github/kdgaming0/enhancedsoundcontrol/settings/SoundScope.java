package com.github.kdgaming0.enhancedsoundcontrol.settings;

import java.util.Locale;
import java.util.Objects;

/**
 * Where a sound's value applies: everywhere, or on one SkyBlock island.
 *
 * @param island lowercase island key (the Hypixel location mode, e.g. {@code garden}), or {@code null} for everywhere
 */
public record SoundScope(String island) {

    public static final SoundScope EVERYWHERE = new SoundScope(null);

    public SoundScope {
        if (island != null) {
            island = island.strip().toLowerCase(Locale.ROOT);
            if (island.isEmpty()) {
                throw new IllegalArgumentException("Island key must not be blank");
            }
        }
    }

    public static SoundScope ofIsland(String island) {
        return new SoundScope(Objects.requireNonNull(island, "island"));
    }

    public boolean isEverywhere() {
        return island == null;
    }
}
