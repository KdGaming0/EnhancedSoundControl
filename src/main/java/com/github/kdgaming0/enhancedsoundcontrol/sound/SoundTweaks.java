package com.github.kdgaming0.enhancedsoundcontrol.sound;

import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.config.EnhancedSoundControlConfig;
import com.github.kdgaming0.enhancedsoundcontrol.hypixel.HypixelLocation;
import com.github.kdgaming0.enhancedsoundcontrol.hypixel.SkyBlockIslands;
import com.github.kdgaming0.enhancedsoundcontrol.util.Lang;
import eu.midnightdust.lib.config.MidnightConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-sound tweaks (volume 0-200%, frequency 0-100%): a base ("Everywhere")
 * tweak plus optional per-SkyBlock-island overrides, with debounced
 * persistence to config/enhancedsoundcontrol.tweaks.json (the file format
 * lives in {@link SoundTweaksIo}). Playback uses the current island's
 * override if one exists, else the base tweak.
 *
 * <p><b>Baselines.</b> The store has two independent profiles, picked by
 * {@link EnhancedSoundControlConfig#silentMode}, and each has its own baseline
 * - the values a sound plays at when nothing is stored for it:
 * <ul>
 * <li>Normal mode: baseline {@link #DEFAULT} (vanilla). An entry means
 * "turn this one down/up" - a blocklist.</li>
 * <li>Silent mode: baseline {@link #MUTED}. An entry means "let this one
 * through" - an allowlist.</li>
 * </ul>
 * Everything baseline-sensitive therefore compares against {@link #baseline()}
 * rather than against {@code DEFAULT}: in particular a base tweak equal to the
 * baseline is pruned, so in silent mode setting a sound to 100/100 <i>stores</i>
 * an entry instead of deleting one. The profiles are kept apart so switching
 * modes is instant and lossless in both directions.
 */
public final class SoundTweaks {

    public static final int MAX_VOLUME = 200;
    public static final int DEFAULT_VOLUME = 100;
    public static final int MAX_FREQUENCY = 100;
    public static final int DEFAULT_FREQUENCY = 100;
    public static final Tweak DEFAULT = new Tweak(DEFAULT_VOLUME, DEFAULT_FREQUENCY);
    public static final Tweak MUTED = new Tweak(0, DEFAULT_FREQUENCY);

    // Concurrent because the playback mixin reads it from the sound engine's
    // threads while the GUI mutates it on the render thread.
    static final Map<Identifier, Config> NORMAL_TWEAKS = new ConcurrentHashMap<>();
    static final Map<Identifier, Config> SILENT_TWEAKS = new ConcurrentHashMap<>();
    private static final long SETTLE_MILLIS = 1_500;

    private static int revision;
    private static volatile boolean dirty;
    private static volatile long lastChangeMillis;
    private static volatile @Nullable SoundInstance previewInstance;
    private static volatile int previewVolume = DEFAULT_VOLUME;

    private SoundTweaks() {
    }

    // --- Mode --------------------------------------------------------------

    /**
     * True when every sound is muted unless it has an entry (the allowlist profile).
     */
    public static boolean isSilentMode() {
        return EnhancedSoundControlConfig.silentMode;
    }

    /**
     * The values a sound plays at when nothing is stored for it in the active profile.
     */
    public static Tweak baseline() {
        return EnhancedSoundControlConfig.silentMode ? MUTED : DEFAULT;
    }

    /**
     * The active profile's entries. Both profiles are kept loaded so switching
     * modes neither loses nor mixes the two sets of edits.
     */
    static Map<Identifier, Config> store() {
        return EnhancedSoundControlConfig.silentMode ? SILENT_TWEAKS : NORMAL_TWEAKS;
    }

    /**
     * Switches profile and persists the choice. Bumps the revision so every
     * revision-keyed GUI cache re-reads the now-different store.
     */
    public static void setSilentMode(boolean silent) {
        if (EnhancedSoundControlConfig.silentMode == silent) return;
        EnhancedSoundControlConfig.silentMode = silent;
        MidnightConfig.write(EnhancedSoundControl.MOD_ID);
        changed();
    }

    /**
     * The base ("Everywhere") tweak, or the baseline when the sound is untouched.
     */
    public static Tweak get(Identifier id) {
        Config config = store().get(id);
        return config == null ? baseline() : config.base;
    }

    /**
     * The tweak for one scope; mode == null means the base scope.
     */
    public static Tweak getScoped(Identifier id, @Nullable String mode) {
        Config config = store().get(id);
        if (config == null) return baseline();
        if (mode == null) return config.base;
        return config.islands.getOrDefault(mode, baseline());
    }

    // --- Store -------------------------------------------------------------

    /**
     * What the playback hook applies right now, honoring the player's current
     * SkyBlock island. In normal mode this is null when nothing relevant is
     * edited, so the mixin can bail out cheaply; in silent mode there is no
     * such fast path, because an untouched sound has to be actively muted.
     * An island override applies even at baseline values — that's how an island
     * opts back out from under a non-baseline base.
     */
    public static @Nullable Tweak getEffective(Identifier id) {
        boolean silent = EnhancedSoundControlConfig.silentMode;
        Config config = (silent ? SILENT_TWEAKS : NORMAL_TWEAKS).get(id);
        if (config != null) {
            String mode = HypixelLocation.currentMode();
            if (mode != null) {
                Tweak island = config.islands.get(mode);
                if (island != null) return island;
            }
            if (!config.base.equals(silent ? MUTED : DEFAULT)) return config.base;
        }
        return silent ? MUTED : null;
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
        Config config = store().get(id);
        return config != null && config.islands.containsKey(mode);
    }

    public static boolean isEdited(Identifier id) {
        return store().containsKey(id);
    }

    public static List<Identifier> editedIds() {
        // Sorted for a stable Edited-tab order (ConcurrentHashMap iteration order is arbitrary).
        List<Identifier> ids = new ArrayList<>(store().keySet());
        ids.sort(null);
        return ids;
    }

    public static int editedCount() {
        return store().size();
    }

    /**
     * Island modes that have an override for this sound.
     */
    public static Set<String> islandModes(Identifier id) {
        Config config = store().get(id);
        return config == null ? Set.of() : new LinkedHashSet<>(config.islands.keySet());
    }

    /**
     * Allocation-free override count for per-frame UI checks.
     */
    public static int islandOverrideCount(Identifier id) {
        Config config = store().get(id);
        return config == null ? 0 : config.islands.size();
    }

    /**
     * Every island mode referenced by any saved tweak (keeps stale islands selectable).
     */
    public static Set<String> allReferencedIslandModes() {
        Set<String> modes = new LinkedHashSet<>();
        store().values().forEach(config -> modes.addAll(config.islands.keySet()));
        return modes;
    }

    /**
     * Edited-tab row summary, e.g. "Vol 70% · 2 islands".
     */
    public static String summaryFor(Identifier id) {
        Config config = store().get(id);
        if (config == null) return "";
        String base = config.base.summarize();
        if (config.islands.isEmpty()) return base;
        String islands = config.islands.size() == 1
                ? SkyBlockIslands.displayName(config.islands.keySet().iterator().next())
                : Lang.get("island.count", config.islands.size());
        return base.isEmpty() ? islands : Lang.get("summary.join", base, islands);
    }

    /**
     * Bumped on every real change so UI components can dirty-check cheaply.
     */
    public static int revision() {
        return revision;
    }

    /**
     * Writes one scope; mode == null writes the base scope. A base equal to the
     * active profile's baseline is deleted (nothing customized), but a
     * baseline-valued island override is stored: it means "play the baseline
     * here" while the base says otherwise.
     *
     * <p>Comparing against the baseline rather than {@link #DEFAULT} is what
     * makes silent mode work — there, writing 100/100 is the customization
     * ("allow this sound"), so it must be stored, not pruned.
     */
    public static void setScoped(Identifier id, @Nullable String mode, Tweak tweak) {
        Tweak baseline = baseline();
        if (mode == null && tweak.equals(baseline)) {
            resetScoped(id, null);
            return;
        }
        Config config = store().computeIfAbsent(id, key -> new Config(baseline));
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
        Map<Identifier, Config> store = store();
        Config config = store.get(id);
        if (config == null) return;
        Tweak baseline = baseline();
        boolean removed;
        if (mode == null) {
            removed = !config.base.equals(baseline);
            config.base = baseline;
        } else {
            removed = config.islands.remove(mode) != null;
        }
        if (config.isEmpty(baseline)) store.remove(id);
        if (removed) changed();
    }

    /**
     * Removes the sound entirely: base tweak and every island override.
     */
    public static void reset(Identifier id) {
        if (store().remove(id) != null) {
            changed();
        }
    }

    /**
     * Clears the active profile only; the other profile's edits are untouched.
     */
    public static void resetAll() {
        Map<Identifier, Config> store = store();
        if (!store.isEmpty()) {
            store.clear();
            changed();
        }
    }

    /**
     * Removes every island override for this sound; the base ("Everywhere") tweak is kept.
     */
    public static void resetAllIslands(Identifier id) {
        Map<Identifier, Config> store = store();
        Config config = store.get(id);
        if (config == null || config.islands.isEmpty()) return;
        config.islands.clear();
        if (config.isEmpty(baseline())) store.remove(id);
        changed();
    }

    /**
     * Load-time write straight into a named profile, bypassing the baseline
     * pruning in {@link #setScoped} — the inactive profile must not be pruned
     * against the active profile's baseline. Followed by {@link #pruneLoaded()}.
     */
    static void putLoaded(boolean silentProfile, Identifier id, @Nullable String island, Tweak tweak) {
        Tweak baseline = silentProfile ? MUTED : DEFAULT;
        Config config = (silentProfile ? SILENT_TWEAKS : NORMAL_TWEAKS)
                .computeIfAbsent(id, key -> new Config(baseline));
        if (island == null) {
            config.base = tweak;
        } else {
            config.islands.put(island, tweak);
        }
    }

    /**
     * Drops entries a hand-edited file may contain that say nothing (base at the
     * profile's baseline, no island overrides), each against its own baseline.
     */
    static void pruneLoaded() {
        NORMAL_TWEAKS.values().removeIf(config -> config.isEmpty(DEFAULT));
        SILENT_TWEAKS.values().removeIf(config -> config.isEmpty(MUTED));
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

        /**
         * True when this tweak says nothing in the active profile — vanilla in
         * normal mode, muted in silent mode.
         */
        public boolean isBaseline() {
            return equals(baseline());
        }

        public boolean isMuted() {
            return volume == 0 || frequency == 0;
        }

        /**
         * Inline summary for list rows, e.g. "Vol 70% · Freq 10%", or in silent
         * mode "Allowed · Vol 70%". Empty when the tweak is at the baseline.
         */
        public String summarize() {
            boolean silent = EnhancedSoundControlConfig.silentMode;
            if (equals(silent ? MUTED : DEFAULT)) return "";
            if (isMuted()) return Lang.get("summary.muted");
            String vol = volume != DEFAULT_VOLUME ? Lang.get("summary.volume", volume) : "";
            String freq = frequency != DEFAULT_FREQUENCY ? Lang.get("summary.frequency", frequency) : "";
            String detail = vol.isEmpty() || freq.isEmpty() ? vol + freq : Lang.get("summary.join", vol, freq);
            if (!silent) return detail;
            // In silent mode a stored entry is an exception to the mute, so lead with that.
            String allowed = Lang.get("summary.allowed");
            return detail.isEmpty() ? allowed : Lang.get("summary.join", allowed, detail);
        }
    }

    /**
     * Base tweak plus island overrides for one sound. Pruned once the base is
     * back at its profile's baseline and no overrides remain.
     */
    static final class Config {
        final Map<String, Tweak> islands = new ConcurrentHashMap<>();
        volatile Tweak base;

        Config(Tweak baseline) {
            this.base = baseline;
        }

        boolean isEmpty(Tweak baseline) {
            return base.equals(baseline) && islands.isEmpty();
        }
    }
}
