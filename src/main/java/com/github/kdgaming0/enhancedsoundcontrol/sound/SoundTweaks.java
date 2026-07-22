package com.github.kdgaming0.enhancedsoundcontrol.sound;

import com.github.kdgaming0.enhancedsoundcontrol.hypixel.HypixelLocation;
import com.github.kdgaming0.enhancedsoundcontrol.hypixel.SkyBlockIslands;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-sound tweaks (volume 0-200%, frequency 0-100%): a base ("Everywhere")
 * tweak plus optional per-SkyBlock-island overrides, with debounced
 * persistence to config/enhancedsoundcontrol.tweaks.json (the file format
 * lives in {@link SoundTweaksIo}). Playback uses the current island's
 * override if one exists, else the base tweak.
 */
public final class SoundTweaks {

    public static final int MAX_VOLUME = 200;
    public static final int DEFAULT_VOLUME = 100;
    public static final int MAX_FREQUENCY = 100;
    public static final int DEFAULT_FREQUENCY = 100;
    public static final Tweak DEFAULT = new Tweak(DEFAULT_VOLUME, DEFAULT_FREQUENCY);

    // Concurrent because the playback mixin reads it from the sound engine's
    // threads while the GUI mutates it on the render thread.
    static final Map<Identifier, Config> TWEAKS = new ConcurrentHashMap<>();
    private static final long SETTLE_MILLIS = 1_500;

    private static int revision;
    private static volatile boolean dirty;
    private static volatile long lastChangeMillis;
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
     * bail out cheaply. An island override applies even at default values —
     * that's how an island opts back into vanilla under a non-default base.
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
        if (mode != null && hasIslandOverride(id, mode)) {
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
        // Sorted for a stable Edited-tab order (ConcurrentHashMap iteration order is arbitrary).
        List<Identifier> ids = new ArrayList<>(TWEAKS.keySet());
        ids.sort(null);
        return ids;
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
     * Allocation-free override count for per-frame UI checks.
     */
    public static int islandOverrideCount(Identifier id) {
        Config config = TWEAKS.get(id);
        return config == null ? 0 : config.islands.size();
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
     * Writes one scope; mode == null writes the base scope. A fully-default base
     * is deleted (nothing customized), but a default-valued island override is
     * stored: it means "play vanilla here" while the base says otherwise.
     */
    public static void setScoped(Identifier id, @Nullable String mode, Tweak tweak) {
        if (mode == null && tweak.isDefault()) {
            resetScoped(id, null);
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

    private static void changed() {
        revision++;
        dirty = true;
        lastChangeMillis = System.currentTimeMillis();
    }

    // --- Persistence (debounced so slider drags don't hammer the disk) -----

    public static void load() {
        SoundTweaksIo.load();
    }

    /**
     * Called every client tick; flushes once changes have settled.
     */
    public static void tick() {
        if (dirty && System.currentTimeMillis() - lastChangeMillis >= SETTLE_MILLIS) {
            SoundTweaksIo.save();
        }
    }

    public static void saveIfDirty() {
        if (dirty) SoundTweaksIo.save();
    }

    /**
     * Called by SoundTweaksIo after a successful load or save.
     */
    static void markClean() {
        dirty = false;
    }

    // --- Previews (the edit panel's Test button) ---------------------------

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
    static final class Config {
        // Read by the playback mixin off-thread, mutated by the GUI on the render thread.
        final Map<String, Tweak> islands = new ConcurrentHashMap<>();
        volatile Tweak base = DEFAULT;

        boolean isEmpty() {
            return base.isDefault() && islands.isEmpty();
        }
    }
}
