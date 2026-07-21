package com.github.kdgaming0.enhancedsoundcontrol.sound;

import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Per-sound tweaks (volume 0-200%, frequency 0-100%), their store, debounced
 * persistence to config/enhancedsoundcontrol.tweaks.json, and test previews.
 */
public final class SoundTweaks {

    public static final int MAX_VOLUME = 200;
    public static final int DEFAULT_VOLUME = 100;
    public static final int MAX_FREQUENCY = 100;
    public static final int DEFAULT_FREQUENCY = 100;
    public static final Tweak DEFAULT = new Tweak(DEFAULT_VOLUME, DEFAULT_FREQUENCY);

    private static final Map<Identifier, Tweak> TWEAKS = new LinkedHashMap<>();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("enhancedsoundcontrol.tweaks.json");
    private static final long SETTLE_MILLIS = 1_500;

    private static int revision;
    private static boolean dirty;
    private static long lastChangeMillis;
    private static @Nullable SoundInstance previewInstance;

    private SoundTweaks() {
    }

    /** Immutable tweak values; the constructor clamps out-of-range input. */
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

        /** Inline summary for list rows, e.g. "Vol 70% · Freq 10%". Empty when default. */
        public String summarize() {
            if (isDefault()) return "";
            if (isMuted()) return "Muted";
            String vol = volume != DEFAULT_VOLUME ? "Vol " + volume + "%" : "";
            String freq = frequency != DEFAULT_FREQUENCY ? "Freq " + frequency + "%" : "";
            return vol.isEmpty() || freq.isEmpty() ? vol + freq : vol + " · " + freq;
        }
    }

    // --- Store -------------------------------------------------------------

    public static Tweak get(Identifier id) {
        return TWEAKS.getOrDefault(id, DEFAULT);
    }

    /** The stored tweak, or null when the sound is unedited. Used by the playback hook. */
    public static @Nullable Tweak getIfEdited(Identifier id) {
        return TWEAKS.get(id);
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

    /** Bumped on every real change so UI components can dirty-check cheaply. */
    public static int revision() {
        return revision;
    }

    public static void set(Identifier id, Tweak tweak) {
        if (tweak.isDefault()) {
            reset(id);
        } else if (!tweak.equals(TWEAKS.put(id, tweak))) {
            changed();
        }
    }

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

    // --- Persistence (debounced so slider drags don't hammer the disk) -----

    public static void load() {
        if (!Files.exists(FILE)) return;
        try (Reader reader = Files.newBufferedReader(FILE)) {
            Map<String, Tweak> data = GSON.fromJson(reader,
                    new TypeToken<Map<String, Tweak>>() {}.getType());
            if (data != null) {
                data.forEach((id, tweak) -> {
                    try {
                        set(Identifier.parse(id), tweak);
                    } catch (Exception e) {
                        EnhancedSoundControl.LOGGER.warn("Skipping invalid tweak entry: {}", id);
                    }
                });
            }
        } catch (Exception e) {
            EnhancedSoundControl.LOGGER.warn("Failed to read sound tweaks, using defaults", e);
        }
        dirty = false;
    }

    /** Called every client tick; flushes once changes have settled. */
    public static void tick() {
        if (dirty && System.currentTimeMillis() - lastChangeMillis >= SETTLE_MILLIS) {
            save();
        }
    }

    public static void saveIfDirty() {
        if (dirty) save();
    }

    private static void save() {
        Map<String, Tweak> data = new LinkedHashMap<>();
        TWEAKS.forEach((id, tweak) -> data.put(id.toString(), tweak));
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) {
                GSON.toJson(data, writer);
            }
            dirty = false;
        } catch (IOException e) {
            EnhancedSoundControl.LOGGER.warn("Failed to save sound tweaks", e);
        }
    }

    private static void changed() {
        revision++;
        dirty = true;
        lastChangeMillis = System.currentTimeMillis();
    }

    // --- Previews (the edit panel's Test button) ---------------------------

    /** Plays a sound once at full base volume; the mixin skips the frequency gate but keeps the volume tweak. Render thread only. */
    public static void preview(Identifier id) {
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.getValue(id);
        if (event == null) return;
        SimpleSoundInstance instance = SimpleSoundInstance.forUI(event, 1.0F);
        previewInstance = instance;
        try {
            Minecraft.getInstance().getSoundManager().play(instance);
        } finally {
            previewInstance = null;
        }
    }

    public static boolean isPreview(SoundInstance instance) {
        return instance == previewInstance;
    }
}
