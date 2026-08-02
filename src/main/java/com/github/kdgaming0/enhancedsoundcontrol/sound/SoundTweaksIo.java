package com.github.kdgaming0.enhancedsoundcontrol.sound;

import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.hypixel.SkyBlockIslands;
import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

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
 * <p>Format v3:
 * { "islandNames": { "mode": "Display Name" },
 * "profiles": { "normal": { "ns:path": { "volume": 70, "frequency": 100,
 * "islands": { "mining_3": { "volume": 5, "frequency": 100 } } } },
 * "silent": { "ns:path": { ... } } } }
 * The two profiles are the normal and silent-mode tweak sets; which one is
 * active is a user setting, not part of this file.
 *
 * <p>v2 files have a flat "sounds" object instead of "profiles" and v1 files
 * are a bare { "ns:path": { "volume", "frequency" } } map with no island
 * overrides; both load into the normal profile, leaving silent mode empty.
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
            if (root.has("islandNames")) {
                SkyBlockIslands.loadLearned(GSON.fromJson(root.get("islandNames"), StringMap.class));
            }
            if (root.has("profiles")) {
                JsonObject profiles = root.getAsJsonObject("profiles");
                loadProfile(profiles.get("normal"), false, true);
                loadProfile(profiles.get("silent"), true, true);
            } else if (root.has("sounds")) {
                loadProfile(root.get("sounds"), false, true);
            } else {
                loadProfile(root, false, false);
            }
        } catch (Exception e) {
            EnhancedSoundControl.LOGGER.warn("Failed to read sound tweaks, using defaults", e);
        }
        SoundTweaks.pruneLoaded();
        SoundTweaks.markClean();
    }

    private static void loadProfile(@Nullable JsonElement profile, boolean silentProfile, boolean withIslands) {
        if (profile == null || !profile.isJsonObject()) return;
        for (Map.Entry<String, JsonElement> entry : profile.getAsJsonObject().entrySet()) {
            loadSound(entry.getKey(), entry.getValue().getAsJsonObject(), silentProfile, withIslands);
        }
    }

    private static void loadSound(String rawId, JsonObject json, boolean silentProfile, boolean withIslands) {
        try {
            Identifier id = Identifier.parse(rawId);
            SoundTweaks.putLoaded(silentProfile, id, null, readTweak(json));
            if (withIslands && json.has("islands")) {
                for (Map.Entry<String, JsonElement> island : json.getAsJsonObject("islands").entrySet()) {
                    SoundTweaks.putLoaded(silentProfile, id, island.getKey(),
                            readTweak(island.getValue().getAsJsonObject()));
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
        JsonObject profiles = new JsonObject();
        profiles.add("normal", writeProfile(SoundTweaks.NORMAL_TWEAKS));
        profiles.add("silent", writeProfile(SoundTweaks.SILENT_TWEAKS));
        root.add("profiles", profiles);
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

    private static JsonObject writeProfile(Map<Identifier, SoundTweaks.Config> tweaks) {
        JsonObject sounds = new JsonObject();
        // Sorted copies: the store's maps are concurrent and iterate in arbitrary
        // order, which would otherwise reshuffle the file on every save.
        new TreeMap<>(tweaks).forEach((id, config) -> {
            JsonObject sound = writeTweak(config.base);
            if (!config.islands.isEmpty()) {
                JsonObject islands = new JsonObject();
                new TreeMap<>(config.islands).forEach((mode, tweak) -> islands.add(mode, writeTweak(tweak)));
                sound.add("islands", islands);
            }
            sounds.add(id.toString(), sound);
        });
        return sounds;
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
