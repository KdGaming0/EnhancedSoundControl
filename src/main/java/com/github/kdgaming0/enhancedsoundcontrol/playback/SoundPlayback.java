package com.github.kdgaming0.enhancedsoundcontrol.playback;

import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundMode;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundScope;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundSettings;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundTweak;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ThreadLocalRandom;

import static com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl.ISLANDS;
import static com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl.SOUND_SETTINGS;

/**
 * Decides how the game plays each sound: the Minecraft-free half of the playback hook in
 * {@code SoundEngineMixin}. Called on the client thread, where Minecraft starts and updates sounds.
 */
public final class SoundPlayback {

    /**
     * Each sound instance's frequency roll, made the first time its volume is asked for (when it starts).
     * Looping and ticking sounds have their volume recalculated every tick; reusing the roll keeps them
     * steadily on or off instead of flickering. Weak keys drop instances once the game lets go of them.
     */
    private static final Map<SoundInstance, FrequencyRoll> FREQUENCY_ROLLS = new WeakHashMap<>();

    /**
     * What playback depended on at the last tick; a change re-applies volumes to sounds already playing.
     */
    private static @Nullable SoundSettings lastSettings;
    private static boolean lastEnabled;
    private static @Nullable SoundMode lastMode;
    private static ModConfig.@Nullable ListedVolumeBase lastBase;
    private static @Nullable SoundScope lastLocation;

    /**
     * Single-slot cache for back-to-back lookups of the same sound instance (e.g. SubtitleOverlayMixin
     * followed immediately by SoundEngineMixin on the same play). Cleared each tick so no instance is retained.
     */
    private static @Nullable SoundInstance cachedInstance;
    private static @Nullable SoundSettings cachedSettings;
    private static @Nullable SoundMode cachedMode;
    private static @Nullable SoundScope cachedLocation;
    private static @Nullable SoundTweak cachedTweak;

    private SoundPlayback() {
    }

    /**
     * Called at the end of each client tick. Vanilla works out a playing sound's volume again only every
     * tick for ticking sounds and when a category slider moves, so music, records and other plain loops
     * would keep their old volume after an edit, a mode switch, turning the mod off or changing island.
     * When any of those changed, every playing sound's volume is recalculated, the way a Master slider
     * move does it.
     */
    public static void tick(Minecraft minecraft) {
        SoundSettings settings = SOUND_SETTINGS.snapshot();
        boolean enabled = ModConfig.modEnabled;
        SoundMode mode = ModConfig.activeMode();
        ModConfig.ListedVolumeBase base = ModConfig.listedVolumeBase;
        SoundScope location = location();
        boolean changed = settings != lastSettings || enabled != lastEnabled || mode != lastMode
                || base != lastBase || (location != lastLocation && !location.equals(lastLocation));
        boolean first = lastSettings == null;
        lastSettings = settings;
        lastEnabled = enabled;
        lastMode = mode;
        lastBase = base;
        lastLocation = location;
        cachedInstance = null;
        if (changed && !first) {
            minecraft.getSoundManager().refreshCategoryVolume(SoundSource.MASTER);
        }
    }

    /**
     * The active setting for a sound, or null when it plays unchanged (the common, fast case). With the
     * mod turned off every sound plays unchanged, except a Test button preview, which still plays the
     * volume its slider shows.
     */
    public static @Nullable SoundTweak tweakFor(SoundInstance instance) {
        SoundTweak preview = SoundPreview.tweakOf(instance);
        if (preview != null) {
            return preview;
        }
        if (!ModConfig.modEnabled) {
            return null;
        }
        SoundMode mode = ModConfig.activeMode();
        SoundSettings settings = SOUND_SETTINGS.snapshot();
        if (mode == SoundMode.NORMAL && settings.profile(mode).sounds().isEmpty()) {
            return null;
        }
        SoundScope location = location();
        if (instance == cachedInstance && settings == cachedSettings && mode == cachedMode
                && location == cachedLocation) {
            return cachedTweak;
        }
        SoundTweak tweak = settings.resolve(mode, instance.getIdentifier(), location);
        SoundTweak result = mode == SoundMode.NORMAL
                && tweak.volume() == 100 && tweak.frequency() == SoundTweak.MAX_FREQUENCY
                ? null : tweak;
        cachedInstance = instance;
        cachedSettings = settings;
        cachedMode = mode;
        cachedLocation = location;
        cachedTweak = result;
        return result;
    }

    /**
     * Where the player is: the current SkyBlock island, whose overrides win over Everywhere, or Everywhere.
     */
    private static SoundScope location() {
        SoundScope island = ISLANDS.currentIsland();
        return island != null ? island : SoundScope.EVERYWHERE;
    }

    /**
     * False when the sound lost its frequency roll and should play at volume 0.
     *
     * <p>The roll is a number from 0 to 99 kept for the instance; the sound plays while it is below the
     * Frequency. Moving the slider therefore acts on playing sounds at once and both ways, and never makes
     * them flicker. With {@link ModConfig#reRollLoopingSounds}, a sound that goes from silent to audible on
     * its own ({@code ownVolume}, e.g. a minecart starting to move) gets a new roll: each start counts as a
     * new play, and the decision is made while the sound is silent, so nothing cuts out mid-sound.
     */
    public static boolean passesFrequency(SoundInstance instance, float ownVolume, SoundTweak tweak) {
        int frequency = tweak.frequency();
        if (frequency >= SoundTweak.MAX_FREQUENCY) {
            return true;
        }
        if (frequency <= 0) {
            return false;
        }
        boolean silent = ownVolume <= 0.0F;
        FrequencyRoll roll = FREQUENCY_ROLLS.get(instance);
        if (roll == null) {
            roll = new FrequencyRoll(silent);
            FREQUENCY_ROLLS.put(instance, roll);
        } else if (roll.silent && !silent && ModConfig.reRollLoopingSounds) {
            roll.reRoll();
        }
        roll.silent = silent;
        return roll.value < frequency;
    }

    public static boolean isSilent(SoundInstance instance) {
        if (SoundPreview.isPreview(instance)) {
            return false;
        }
        SoundTweak tweak = tweakFor(instance);
        return tweak != null
                && (tweak.volume() <= 0 || !passesFrequency(instance, instance.getVolume(), tweak));
    }

    /**
     * One sound instance's roll, and whether the sound was silent on its own when last seen.
     */
    private static final class FrequencyRoll {

        private int value;
        private boolean silent;

        private FrequencyRoll(boolean silent) {
            this.silent = silent;
            reRoll();
        }

        private void reRoll() {
            value = ThreadLocalRandom.current().nextInt(SoundTweak.MAX_FREQUENCY);
        }
    }

    /**
     * True when the sound has a volume of its own in the active list (not the mode's default), which is
     * when {@link ModConfig#listedVolumeBase} decides which vanilla sliders still apply to it.
     */
    public static boolean hasOwnVolume(SoundTweak tweak) {
        SoundMode mode = ModConfig.activeMode();
        return tweak.volume() != mode.baseline().volume();
    }

    public static float scale(float volume, SoundTweak tweak) {
        return volume * tweak.volume() / 100.0F;
    }
}
