package com.github.kdgaming0.enhancedsoundcontrol.settings;

/**
 * Volume and frequency for one sound in one scope, both in whole percent.
 */
public record SoundTweak(int volume, int frequency) {

    public static final int MAX_VOLUME = 200;
    public static final int MAX_FREQUENCY = 100;

    public SoundTweak {
        volume = Math.clamp(volume, 0, MAX_VOLUME);
        frequency = Math.clamp(frequency, 0, MAX_FREQUENCY);
    }

    public SoundTweak withVolume(int volume) {
        return new SoundTweak(volume, frequency);
    }

    public SoundTweak withFrequency(int frequency) {
        return new SoundTweak(volume, frequency);
    }
}
