package com.github.kdgaming0.enhancedsoundcontrol.sound;

import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.hypixel.HypixelLocation;
import com.github.kdgaming0.enhancedsoundcontrol.hypixel.SkyBlockIslands;
import com.google.gson.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Per-sound tweaks (volume 0-200%, frequency 0-100%): a base ("Everywhere")
 * tweak plus optional per-SkyBlock-island overrides, with debounced
 * persistence to config/enhancedsoundcontrol.tweaks.json. Playback uses the
 * current island's override if one exists, else the base tweak.
 */
public final class SoundTweaks {

    public static final int MAX_VOLUME = 200;
    public static final int DEFAULT_VOLUME = 100;
    public static final int MAX_FREQUENCY = 100;
    public static final int DEFAULT_FREQUENCY = 100;
    public static final Tweak DEFAULT = new Tweak(DEFAULT_VOLUME, DEFAULT_FREQUENCY);

    private static final Map<Identifier, Config> TWEAKS = new LinkedHashMap<>();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("enhancedsoundcontrol.tweaks.json");
    private static final long SETTLE_MILLIS = 1_500;

    private static int revision;
    private static boolean dirty;
    private static long lastChangeMillis;
    private static @Nullable SoundInstance previewInstance;
    private static int previewVolume = DEFAULT_VOLUME;

    private SoundTweaks() {
    }

    /**
     * The base ("Everywhere") tweak.
     */
    public static Tweak get(Identifier id) {
        Config config = TWEAKS.get(id);
        return config == null ? DEFAULT : config.base;
    }

    /**
     * The tweak for one scope; mode == null means the base scope.
     */
    public static Tweak getScoped(Identifier id, @Nullable String mode) {
        Config config = TWEAKS.get(id);
        if (config == null) return DEFAULT;
        if (mode == null) return config.base;
        return config.islands.getOrDefault(mode, DEFAULT);
    }

    // --- Store -------------------------------------------------------------

    /**
     * What the playback hook applies right now, honoring the player's current
     * SkyBlock island. Null when nothing relevant is edited so the mixin can
     * bail out cheaply. Note: an island override at default values still
     * counts as "no override" and falls through to the base tweak.
     */
    public static @Nullable Tweak getEffective(Identifier id) {
        Config config = TWEAKS.get(id);
        if (config == null) return null;
        String mode = HypixelLocation.currentMode();
        if (mode != null) {
            Tweak island = config.islands.get(mode);
            if (island != null) return island;
        }
        return config.base.isDefault() ? null : config.base;
    }

    /**
     * What a target's sliders should show: the island's override if it has one, else the base.
     */
    public static Tweak resolveForTarget(Identifier id, @Nullable String mode) {
        if (mode != null && islandModes(id).contains(mode)) {
            return getScoped(id, mode);
        }
        return get(id);
    }

    public static boolean hasIslandOverride(Identifier id, String mode) {
        Config config = TWEAKS.get(id);
        return config != null && config.islands.containsKey(mode);
    }

    public static boolean isEdited(Identifier id) {
        return TWEAKS.containsKey(id);
    }

    public static List<Identifier> editedIds() {
        return new ArrayList<>(TWEAKS.keySet());
    }

    public static int editedCount() {
        return TWEAKS.size();
    }

    /**
     * Island modes that have an override for this sound.
     */
    public static Set<String> islandModes(Identifier id) {
        Config config = TWEAKS.get(id);
        return config == null ? Set.of() : new LinkedHashSet<>(config.islands.keySet());
    }

    /**
     * Every island mode referenced by any saved tweak (keeps stale islands selectable).
     */
    public static Set<String> allReferencedIslandModes() {
        Set<String> modes = new LinkedHashSet<>();
        TWEAKS.values().forEach(config -> modes.addAll(config.islands.keySet()));
        return modes;
    }

    /**
     * Edited-tab row summary, e.g. "Vol 70% · 2 islands".
     */
    public static String summaryFor(Identifier id) {
        Config config = TWEAKS.get(id);
        if (config == null) return "";
        String base = config.base.summarize();
        if (config.islands.isEmpty()) return base;
        String islands = config.islands.size() == 1
                ? SkyBlockIslands.displayName(config.islands.keySet().iterator().next())
                : config.islands.size() + " islands";
        return base.isEmpty() ? islands : base + " · " + islands;
    }

    /**
     * Bumped on every real change so UI components can dirty-check cheaply.
     */
    public static int revision() {
        return revision;
    }

    /**
     * Writes one scope; mode == null writes the base scope. Default values delete the scope.
     */
    public static void setScoped(Identifier id, @Nullable String mode, Tweak tweak) {
        if (tweak.isDefault()) {
            resetScoped(id, mode);
            return;
        }
        Config config = TWEAKS.computeIfAbsent(id, key -> new Config());
        if (mode == null) {
            if (!tweak.equals(config.base)) {
                config.base = tweak;
                changed();
            }
        } else if (!tweak.equals(config.islands.put(mode, tweak))) {
            changed();
        }
    }

    /**
     * Removes one scope; mode == null resets the base scope but keeps island overrides.
     */
    public static void resetScoped(Identifier id, @Nullable String mode) {
        Config config = TWEAKS.get(id);
        if (config == null) return;
        boolean removed;
        if (mode == null) {
            removed = !config.base.isDefault();
            config.base = DEFAULT;
        } else {
            removed = config.islands.remove(mode) != null;
        }
        if (config.isEmpty()) TWEAKS.remove(id);
        if (removed) changed();
    }

    /**
     * Removes the sound entirely: base tweak and every island override.
     */
    public static void reset(Identifier id) {
        if (TWEAKS.remove(id) != null) {
            changed();
        }
    }

    public static void resetAll() {
        if (!TWEAKS.isEmpty()) {
            TWEAKS.clear();
            changed();
        }
    }

    /**
     * Removes every island override for this sound; the base ("Everywhere") tweak is kept.
     */
    public static void resetAllIslands(Identifier id) {
        Config config = TWEAKS.get(id);
        if (config == null || config.islands.isEmpty()) return;
        config.islands.clear();
        if (config.isEmpty()) TWEAKS.remove(id);
        changed();
    }

    /**
     * Called (possibly off-thread) when SkyBlockIslands learns a new island name.
     */
    public static void islandNamesChanged() {
        dirty = true;
        lastChangeMillis = System.currentTimeMillis();
    }

    public static void load() {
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
        dirty = false;
    }

    private static void loadSound(String rawId, JsonObject json, boolean withIslands) {
        try {
            Identifier id = Identifier.parse(rawId);
            setScoped(id, null, readTweak(json));
            if (withIslands && json.has("islands")) {
                for (Map.Entry<String, JsonElement> island : json.getAsJsonObject("islands").entrySet()) {
                    setScoped(id, island.getKey(), readTweak(island.getValue().getAsJsonObject()));
                }
            }
        } catch (Exception e) {
            EnhancedSoundControl.LOGGER.warn("Skipping invalid tweak entry: {}", rawId);
        }
    }

    // --- Persistence (debounced so slider drags don't hammer the disk) -----
    //
    // Format v2:
    //   { "islandNames": { "mode": "Display Name" },
    //     "sounds": { "ns:path": { "volume": 70, "frequency": 100,
    //                              "islands": { "mining_3": { "volume": 5, "frequency": 100 } } } } }
    // Legacy (v1) files are a flat { "ns:path": { "volume", "frequency" } } map
    // and load as base-only tweaks.

    /**
     * Missing fields fall back to defaults rather than 0 (which would mean muted).
     */
    private static Tweak readTweak(JsonObject json) {
        int volume = json.has("volume") ? json.get("volume").getAsInt() : DEFAULT_VOLUME;
        int frequency = json.has("frequency") ? json.get("frequency").getAsInt() : DEFAULT_FREQUENCY;
        return new Tweak(volume, frequency);
    }

    /**
     * Called every client tick; flushes once changes have settled.
     */
    public static void tick() {
        if (dirty && System.currentTimeMillis() - lastChangeMillis >= SETTLE_MILLIS) {
            save();
        }
    }

    public static void saveIfDirty() {
        if (dirty) save();
    }

    private static void save() {
        JsonObject root = new JsonObject();
        Map<String, String> learned = SkyBlockIslands.learnedSnapshot();
        if (!learned.isEmpty()) {
            root.add("islandNames", GSON.toJsonTree(learned));
        }
        JsonObject sounds = new JsonObject();
        TWEAKS.forEach((id, config) -> {
            JsonObject sound = writeTweak(config.base);
            if (!config.islands.isEmpty()) {
                JsonObject islands = new JsonObject();
                config.islands.forEach((mode, tweak) -> islands.add(mode, writeTweak(tweak)));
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
            dirty = false;
        } catch (IOException e) {
            EnhancedSoundControl.LOGGER.warn("Failed to save sound tweaks", e);
        }
    }

    private static JsonObject writeTweak(Tweak tweak) {
        JsonObject json = new JsonObject();
        json.addProperty("volume", tweak.volume());
        json.addProperty("frequency", tweak.frequency());
        return json;
    }

    private static void changed() {
        revision++;
        dirty = true;
        lastChangeMillis = System.currentTimeMillis();
    }

    /**
     * Plays a sound once at the given volume, skipping the frequency gate so
     * Test always makes a sound. The instance stays referenced (not cleared)
     * because the engine may resolve its volume after play() returns.
     */
    public static void preview(Identifier id, int volumePercent) {
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.getValue(id);
        if (event == null) return;
        previewVolume = volumePercent;
        previewInstance = SimpleSoundInstance.forUI(event, 1.0F);
        Minecraft.getInstance().getSoundManager().play(previewInstance);
    }

    public static boolean isPreview(SoundInstance instance) {
        return instance == previewInstance;
    }

    public static int previewVolume() {
        return previewVolume;
    }

    // --- Previews (the edit panel's Test button) ---------------------------

    /**
     * Immutable tweak values; the constructor clamps out-of-range input.
     */
    public record Tweak(int volume, int frequency) {
        public Tweak {
            volume = Mth.clamp(volume, 0, MAX_VOLUME);
            frequency = Mth.clamp(frequency, 0, MAX_FREQUENCY);
        }

        public boolean isDefault() {
            return volume == DEFAULT_VOLUME && frequency == DEFAULT_FREQUENCY;
        }

        public boolean isMuted() {
            return volume == 0 || frequency == 0;
        }

        /**
         * Inline summary for list rows, e.g. "Vol 70% · Freq 10%". Empty when default.
         */
        public String summarize() {
            if (isDefault()) return "";
            if (isMuted()) return "Muted";
            String vol = volume != DEFAULT_VOLUME ? "Vol " + volume + "%" : "";
            String freq = frequency != DEFAULT_FREQUENCY ? "Freq " + frequency + "%" : "";
            return vol.isEmpty() || freq.isEmpty() ? vol + freq : vol + " · " + freq;
        }
    }

    /**
     * Base tweak plus island overrides for one sound. Pruned when fully default.
     */
    private static final class Config {
        final Map<String, Tweak> islands = new LinkedHashMap<>();
        Tweak base = DEFAULT;

        boolean isEmpty() {
            return base.isDefault() && islands.isEmpty();
        }
    }

    /**
     * Gson target for the islandNames map.
     */
    private static final class StringMap extends LinkedHashMap<String, String> {
    }
}