package com.github.kdgaming0.enhancedsoundcontrol.hypixel;

import com.github.kdgaming0.enhancedsoundcontrol.sound.SoundTweaks;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SkyBlock island registry: maps stable mode keys ("mining_3") to display
 * names ("Dwarven Mines"). Ships a built-in table for every known island and
 * learns unknown modes from location packets at runtime (persisted alongside
 * the tweaks file), so islands Hypixel adds later are selectable immediately.
 */
public final class SkyBlockIslands {

    /** Built-in islands in menu order. Mode keys are what hyevent:location reports. */
    private static final Map<String, String> BUILT_IN = new LinkedHashMap<>();

    static {
        BUILT_IN.put("dynamic", "Private Island");
        BUILT_IN.put("garden", "Garden");
        BUILT_IN.put("hub", "Hub");
        BUILT_IN.put("dark_auction", "Dark Auction");
        BUILT_IN.put("farming_1", "The Farming Islands");
        BUILT_IN.put("foraging_1", "The Park");
        BUILT_IN.put("foraging_2", "Galatea");
        BUILT_IN.put("mining_1", "Gold Mine");
        BUILT_IN.put("mining_2", "Deep Caverns");
        BUILT_IN.put("mining_3", "Dwarven Mines");
        BUILT_IN.put("crystal_hollows", "Crystal Hollows");
        BUILT_IN.put("mineshaft", "Glacite Mineshaft");
        BUILT_IN.put("combat_1", "Spider's Den");
        BUILT_IN.put("combat_3", "The End");
        BUILT_IN.put("crimson_isle", "Crimson Isle");
        BUILT_IN.put("fishing_1", "Backwater Bayou");
        BUILT_IN.put("winter", "Jerry's Workshop");
        BUILT_IN.put("rift", "The Rift");
        BUILT_IN.put("dungeon_hub", "Dungeon Hub");
        BUILT_IN.put("dungeon", "Dungeon");
        BUILT_IN.put("instanced", "Kuudra");
    }

    /** Modes learned from location packets this session or loaded from disk. */
    private static final Map<String, String> LEARNED = new ConcurrentHashMap<>();

    private SkyBlockIslands() {
    }

    /** Called from the network thread for every SkyBlock location update. */
    public static void learn(String mode, String mapName) {
        if (BUILT_IN.containsKey(mode)) return;
        if (!mapName.equals(LEARNED.put(mode, mapName))) {
            SoundTweaks.islandNamesChanged();
        }
    }

    public static String displayName(String mode) {
        String name = BUILT_IN.get(mode);
        if (name == null) name = LEARNED.get(mode);
        return name != null ? name : prettify(mode);
    }

    /**
     * All islands for the picker: built-ins in curated order, then learned
     * unknowns, then any modes referenced by saved tweaks (so overrides made
     * on since-renamed islands stay visible and resettable).
     */
    public static List<String> allModes(Collection<String> referencedModes) {
        LinkedHashSet<String> modes = new LinkedHashSet<>(BUILT_IN.keySet());
        modes.addAll(LEARNED.keySet());
        modes.addAll(referencedModes);
        return new ArrayList<>(modes);
    }

    // --- Persistence hooks used by SoundTweaks ----------------------------

    public static Map<String, String> learnedSnapshot() {
        return new LinkedHashMap<>(LEARNED);
    }

    public static void loadLearned(@Nullable Map<String, String> names) {
        if (names != null) {
            names.forEach((mode, name) -> {
                if (!BUILT_IN.containsKey(mode)) LEARNED.put(mode, name);
            });
        }
    }

    /** "crystal_hollows" -> "Crystal Hollows" for modes we have no name for. */
    private static String prettify(String mode) {
        StringBuilder sb = new StringBuilder();
        for (String word : mode.split("_")) {
            if (word.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return sb.length() > 0 ? sb.toString() : mode;
    }
}