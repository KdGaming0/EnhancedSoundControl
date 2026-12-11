package com.github.kdgaming0.enhancedsoundcontrol.settings;

import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.function.BinaryOperator;
import java.util.function.UnaryOperator;

/**
 * Holds the current {@link SoundSettings} snapshot and is the only way to change it.
 * <p>
 * Reads are safe from any thread. Edits, ticking and saving must happen on the client thread.
 * Every edit, including the composite resets, replaces the snapshot in one step, so readers never see a half-applied change.
 */
public final class SoundSettingsStore {

    private static final int SAVE_DELAY_TICKS = 20;
    private static final int SAVE_RETRY_TICKS = 200;

    private final Path file;
    private volatile SoundSettings current = SoundSettings.EMPTY;
    private boolean writable = true;
    private boolean dirty;
    private int ticksUntilSave;

    public SoundSettingsStore(Path file) {
        this.file = file;
    }

    // Reading

    public SoundSettings snapshot() {
        return current;
    }

    /**
     * The value a sound should play with. See {@link SoundSettings#resolve}.
     */
    public SoundTweak resolve(SoundMode mode, Identifier sound, SoundScope location) {
        return current.resolve(mode, sound, location);
    }

    /**
     * What the sliders for this scope show: its own value, or what it falls back to when it has none.
     */
    public SoundTweak get(SoundMode mode, Identifier sound, SoundScope scope) {
        SoundSettings settings = current;
        SoundTweak value = settings.entry(mode, sound).get(scope);
        return value != null ? value : fallback(settings, mode, sound, scope);
    }

    /**
     * What the scope goes back to when reset: the mode baseline for Everywhere, the Everywhere value for an island.
     */
    public SoundTweak fallback(SoundMode mode, Identifier sound, SoundScope scope) {
        return fallback(current, mode, sound, scope);
    }

    /**
     * False means the scope has no value of its own, e.g. an island "Using Everywhere values".
     */
    public boolean hasValue(SoundMode mode, Identifier sound, SoundScope scope) {
        return current.entry(mode, sound).get(scope) != null;
    }

    /**
     * Every sound with at least one setting in the mode, for the Edited tab.
     */
    public Map<Identifier, SoundEntry> edited(SoundMode mode) {
        return current.profile(mode).sounds();
    }

    // Editing

    public void set(SoundMode mode, Identifier sound, SoundScope scope, SoundTweak tweak) {
        Objects.requireNonNull(tweak, "tweak");
        update(settings -> set(settings, mode, sound, scope, tweak));
    }

    /**
     * Sets Volume across {@code scopes} in one atomic update, leaving each scope's Frequency untouched.
     */
    public void setVolume(SoundMode mode, Identifier sound, Collection<SoundScope> scopes, int volume) {
        update(settings -> {
            for (SoundScope scope : scopes) {
                SoundTweak existing = settings.entry(mode, sound).get(scope);
                SoundTweak base = existing != null ? existing : fallback(settings, mode, sound, scope);
                settings = set(settings, mode, sound, scope, base.withVolume(volume));
            }
            return settings;
        });
    }

    /**
     * Sets Frequency across {@code scopes} in one atomic update, leaving each scope's Volume untouched.
     */
    public void setFrequency(SoundMode mode, Identifier sound, Collection<SoundScope> scopes, int frequency) {
        update(settings -> {
            for (SoundScope scope : scopes) {
                SoundTweak existing = settings.entry(mode, sound).get(scope);
                SoundTweak base = existing != null ? existing : fallback(settings, mode, sound, scope);
                settings = set(settings, mode, sound, scope, base.withFrequency(frequency));
            }
            return settings;
        });
    }

    // Resetting, smallest to largest

    public void resetVolume(SoundMode mode, Identifier sound, SoundScope scope) {
        update(settings -> resetVolume(settings, mode, sound, scope));
    }

    public void resetVolume(SoundMode mode, Identifier sound, Collection<SoundScope> scopes) {
        update(settings -> {
            for (SoundScope scope : scopes) {
                settings = resetVolume(settings, mode, sound, scope);
            }
            return settings;
        });
    }

    public void resetFrequency(SoundMode mode, Identifier sound, SoundScope scope) {
        update(settings -> resetFrequency(settings, mode, sound, scope));
    }

    public void resetFrequency(SoundMode mode, Identifier sound, Collection<SoundScope> scopes) {
        update(settings -> {
            for (SoundScope scope : scopes) {
                settings = resetFrequency(settings, mode, sound, scope);
            }
            return settings;
        });
    }

    /**
     * Removes the scope's value. For an island this is "Remove override".
     */
    public void reset(SoundMode mode, Identifier sound, SoundScope scope) {
        update(settings -> reset(settings, mode, sound, scope));
    }

    public void resetAllIslands(SoundMode mode, Identifier sound) {
        update(settings -> resetAllIslands(settings, mode, sound));
    }

    public void resetSound(SoundMode mode, Identifier sound) {
        update(settings -> resetSound(settings, mode, sound));
    }

    public void resetMode(SoundMode mode) {
        update(settings -> resetMode(settings, mode));
    }

    public void resetEverything() {
        update(SoundSettingsStore::resetEverything);
    }

    // Lifecycle

    public void load() {
        SoundSettingsJson.Loaded loaded = SoundSettingsJson.load(file);
        current = loaded.settings();
        writable = loaded.writable();
        dirty = false;
    }

    /**
     * Call once per client tick. Saves shortly after the last change, so a slider drag causes a single write.
     */
    public void tick() {
        if (dirty && --ticksUntilSave <= 0) {
            saveIfDirty();
        }
    }

    public void saveIfDirty() {
        if (!dirty) {
            return;
        }
        if (!writable) {
            dirty = false;
            return;
        }
        try {
            SoundSettingsJson.save(file, current);
            dirty = false;
        } catch (IOException e) {
            ticksUntilSave = SAVE_RETRY_TICKS;
            EnhancedSoundControl.LOGGER.error("Could not save sound settings to {}, retrying in {} ticks", file, SAVE_RETRY_TICKS, e);
        }
    }

    private void update(UnaryOperator<SoundSettings> change) {
        SoundSettings next = change.apply(current);
        if (next.equals(current)) {
            return;
        }
        current = next;
        dirty = true;
        ticksUntilSave = SAVE_DELAY_TICKS;
    }

    private static SoundSettings set(SoundSettings settings, SoundMode mode, Identifier sound, SoundScope scope, SoundTweak tweak) {
        return settings.withEntry(mode, sound, settings.entry(mode, sound).with(scope, tweak));
    }

    private static SoundSettings resetVolume(SoundSettings settings, SoundMode mode, Identifier sound, SoundScope scope) {
        return resetField(settings, mode, sound, scope, (value, fallback) -> value.withVolume(fallback.volume()));
    }

    private static SoundSettings resetFrequency(SoundSettings settings, SoundMode mode, Identifier sound, SoundScope scope) {
        return resetField(settings, mode, sound, scope, (value, fallback) -> value.withFrequency(fallback.frequency()));
    }

    /**
     * Resets one field of the scope's value to what the scope falls back to. The value itself is kept.
     */
    private static SoundSettings resetField(SoundSettings settings, SoundMode mode, Identifier sound, SoundScope scope,
                                            BinaryOperator<SoundTweak> resetter) {
        SoundTweak value = settings.entry(mode, sound).get(scope);
        if (value == null) {
            return settings;
        }
        return set(settings, mode, sound, scope, resetter.apply(value, fallback(settings, mode, sound, scope)));
    }

    private static SoundSettings reset(SoundSettings settings, SoundMode mode, Identifier sound, SoundScope scope) {
        return settings.withEntry(mode, sound, settings.entry(mode, sound).without(scope));
    }

    private static SoundSettings resetAllIslands(SoundSettings settings, SoundMode mode, Identifier sound) {
        for (String island : settings.entry(mode, sound).islands().keySet()) {
            settings = reset(settings, mode, sound, SoundScope.ofIsland(island));
        }
        return settings;
    }

    private static SoundSettings resetSound(SoundSettings settings, SoundMode mode, Identifier sound) {
        settings = reset(settings, mode, sound, SoundScope.EVERYWHERE);
        return resetAllIslands(settings, mode, sound);
    }

    private static SoundSettings resetMode(SoundSettings settings, SoundMode mode) {
        for (Identifier sound : settings.profile(mode).sounds().keySet()) {
            settings = resetSound(settings, mode, sound);
        }
        return settings;
    }

    private static SoundSettings resetEverything(SoundSettings settings) {
        for (SoundMode mode : SoundMode.values()) {
            settings = resetMode(settings, mode);
        }
        return settings;
    }

    /**
     * Everywhere falls back to the mode baseline; an island falls back to the sound's Everywhere value.
     */
    private static SoundTweak fallback(SoundSettings settings, SoundMode mode, Identifier sound, SoundScope scope) {
        if (scope.isEverywhere()) {
            return mode.baseline();
        }
        SoundTweak everywhere = settings.entry(mode, sound).everywhere();
        return everywhere != null ? everywhere : mode.baseline();
    }
}
