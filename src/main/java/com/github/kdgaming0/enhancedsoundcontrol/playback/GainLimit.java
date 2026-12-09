package com.github.kdgaming0.enhancedsoundcontrol.playback;

import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundTweak;
import org.lwjgl.openal.AL;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALCapabilities;
import org.lwjgl.openal.SOFTGainClampEx;

/**
 * Lets sounds set above 100% actually get louder.
 *
 * <p>OpenAL caps each source's gain at {@code AL_MAX_GAIN}, 1.0 by default, so a gain of 2.0 plays no
 * louder than 1.0. The OpenAL Soft extension {@code AL_SOFT_gain_clamp_ex} allows a higher cap, up to the
 * device's {@code AL_GAIN_LIMIT_SOFT}. {@code mixin/ChannelMixin} raises the cap on a sound's own source
 * when its volume first goes above 1.0. Without the extension nothing changes: raising the cap above 1.0
 * is invalid in core OpenAL.
 *
 * <p>Runs on the sound thread, with the OpenAL context current.
 */
public final class GainLimit {

    private static final float DEFAULT_MAX_GAIN = 1.0F;
    private static final float WANTED_MAX_GAIN = SoundTweak.MAX_VOLUME / 100.0F;

    /**
     * The capabilities the limit was read for; a new device or context brings new ones.
     */
    private static ALCapabilities checkedFor;
    private static float amplifiedMaxGain = DEFAULT_MAX_GAIN;

    private GainLimit() {
    }

    /**
     * Raises the cap of an OpenAL source as far as the device allows, up to 200%.
     */
    public static void raise(int source) {
        float maxGain = amplifiedMaxGain();
        if (maxGain > DEFAULT_MAX_GAIN) {
            AL10.alSourcef(source, AL10.AL_MAX_GAIN, maxGain);
        }
    }

    private static float amplifiedMaxGain() {
        ALCapabilities capabilities = AL.getCapabilities();
        if (capabilities != checkedFor) {
            checkedFor = capabilities;
            if (capabilities.AL_SOFT_gain_clamp_ex) {
                amplifiedMaxGain = Math.min(WANTED_MAX_GAIN, AL10.alGetFloat(SOFTGainClampEx.AL_GAIN_LIMIT_SOFT));
                EnhancedSoundControl.LOGGER.info("Volumes above 100% enabled (OpenAL gain limit {})", amplifiedMaxGain);
            } else {
                amplifiedMaxGain = DEFAULT_MAX_GAIN;
                EnhancedSoundControl.LOGGER.info("Volumes above 100% can't raise loud sounds further: "
                        + "the audio device lacks AL_SOFT_gain_clamp_ex");
            }
        }
        return amplifiedMaxGain;
    }
}
