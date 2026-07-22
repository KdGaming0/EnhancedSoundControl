package com.github.kdgaming0.enhancedsoundcontrol.sound;

import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.hypixel.SkyBlockIslands;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * JSON persistence for {@link SoundTweaks}. The store decides when to save
 * (debounced); this class only reads and writes the file.
 *
 * <p>Format v2:
 *   { "islandNames": { "mode": "Display Name" },
 *     "sounds": { "ns:path": { "volume": 70, "frequency": 100,
 *                              "islands": { "mining_3": { "volume": 5, "frequency": 100 } } } } }
 * Legacy (v1) files are a flat { "ns:path": { "volume", "frequency" } } map
 * and load as base-only tweaks.
 */
final class SoundTweaksIo {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("enhancedsoundcontrol.tweaks.json");

    private SoundTweaksIo() {
    }

    static void load() {
        if (!Files.exists(FILE)) return;
        try (Reader reader = Files.newBufferedReader(FILE)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            if (root.has("sounds")) {
                SkyBlockIslands.loadLearned(GSON.fromJson(root.get("islandNames"), StringMap.class));
                for (Map.Entry<String, JsonElement> entry : root.getAsJsonObject("sounds").entrySet()) {
                    loadSound(entry.getKey(), entry.getValue().getAsJsonObject(), true);
                }
            } else {
                for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
                    loadSound(entry.getKey(), entry.getValue().getAsJsonObject(), false);
                }
            }
        } catch (Exception e) {
            EnhancedSoundControl.LOGGER.warn("Failed to read sound tweaks, using defaults", e);
        }
        SoundTweaks.markClean();
    }

    private static void loadSound(String rawId, JsonObject json, boolean withIslands) {
        try {
            Identifier id = Identifier.parse(rawId);
            SoundTweaks.setScoped(id, null, readTweak(json));
            if (withIslands && json.has("islands")) {
                for (Map.Entry<String, JsonElement> island : json.getAsJsonObject("islands").entrySet()) {
                    SoundTweaks.setScoped(id, island.getKey(), readTweak(island.getValue().getAsJsonObject()));
                }
            }
        } catch (Exception e) {
            EnhancedSoundControl.LOGGER.warn("Skipping invalid tweak entry: {}", rawId);
        }
    }

    /**
     * Missing fields fall back to defaults rather than 0 (which would mean muted).
     */
    private static SoundTweaks.Tweak readTweak(JsonObject json) {
        int volume = json.has("volume") ? json.get("volume").getAsInt() : SoundTweaks.DEFAULT_VOLUME;
        int frequency = json.has("frequency") ? json.get("frequency").getAsInt() : SoundTweaks.DEFAULT_FREQUENCY;
        return new SoundTweaks.Tweak(volume, frequency);
    }

    static void save() {
        JsonObject root = new JsonObject();
        Map<String, String> learned = SkyBlockIslands.learnedSnapshot();
        if (!learned.isEmpty()) {
            root.add("islandNames", GSON.toJsonTree(learned));
        }
        JsonObject sounds = new JsonObject();
        // Sorted copies: the store's maps are concurrent and iterate in arbitrary
        // order, which would otherwise reshuffle the file on every save.
        new TreeMap<>(SoundTweaks.TWEAKS).forEach((id, config) -> {
            JsonObject sound = writeTweak(config.base);
            if (!config.islands.isEmpty()) {
                JsonObject islands = new JsonObject();
                new TreeMap<>(config.islands).forEach((mode, tweak) -> islands.add(mode, writeTweak(tweak)));
                sound.add("islands", islands);
            }
            sounds.add(id.toString(), sound);
        });
        root.add("sounds", sounds);
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) {
                GSON.toJson(root, writer);
            }
            SoundTweaks.markClean();
        } catch (IOException e) {
            EnhancedSoundControl.LOGGER.warn("Failed to save sound tweaks", e);
        }
    }

    private static JsonObject writeTweak(SoundTweaks.Tweak tweak) {
        JsonObject json = new JsonObject();
        json.addProperty("volume", tweak.volume());
        json.addProperty("frequency", tweak.frequency());
        return json;
    }

    /**
     * Gson target for the islandNames map.
     */
    private static final class StringMap extends LinkedHashMap<String, String> {
    }
}
