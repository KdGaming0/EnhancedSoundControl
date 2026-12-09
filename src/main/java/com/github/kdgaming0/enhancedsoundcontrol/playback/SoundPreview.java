package com.github.kdgaming0.enhancedsoundcontrol.playback;

import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundTweak;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;

/**
 * The menu's Test button: plays a sound once, centred on the listener, at an explicit volume.
 *
 * <p>The volume is carried by the sound instance itself, so the playback hook uses it instead of looking
 * the sound up: the test plays the value the slider shows (even for an island the player isn't on) and
 * is never skipped by Frequency. The play log ignores previews. Only one plays at a time.
 */
public final class SoundPreview {

    private static @Nullable Instance playing;

    private SoundPreview() {
    }

    /**
     * Stops any running preview, then plays {@code sound} at {@code volume} percent.
     */
    public static void play(Identifier sound, SoundSource category, int volume) {
        stop();
        playing = new Instance(sound, category, volume);
        Minecraft.getInstance().getSoundManager().play(playing);
    }

    public static void stop() {
        if (playing != null) {
            Minecraft.getInstance().getSoundManager().stop(playing);
            playing = null;
        }
    }

    public static boolean isPlaying() {
        return playing != null && Minecraft.getInstance().getSoundManager().isActive(playing);
    }

    /**
     * A preview's own volume, or null when {@code instance} isn't a preview.
     */
    static @Nullable SoundTweak tweakOf(SoundInstance instance) {
        return instance instanceof Instance preview ? preview.tweak : null;
    }

    public static boolean isPreview(SoundInstance instance) {
        return instance instanceof Instance;
    }

    private static final class Instance extends SimpleSoundInstance {

        private final SoundTweak tweak;

        private Instance(Identifier sound, SoundSource category, int volume) {
            super(sound, category, 1.0F, 1.0F, SoundInstance.createUnseededRandom(), false, 0,
                    Attenuation.NONE, 0.0, 0.0, 0.0, true);
            this.tweak = new SoundTweak(volume, SoundTweak.MAX_FREQUENCY);
        }
    }
}
