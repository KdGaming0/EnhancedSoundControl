package com.github.kdgaming0.enhancedsoundcontrol.settings;

/**
 * Each mode has its own independent list of sounds and its own value for sounds that are not in that list.
 */
public enum SoundMode {
    NORMAL("normal", new SoundTweak(100, 100)),
    SILENT("silent", new SoundTweak(0, 100));

    private final String id;
    private final SoundTweak baseline;

    SoundMode(String id, SoundTweak baseline) {
        this.id = id;
        this.baseline = baseline;
    }

    /**
     * Key used for this mode in the JSON file.
     */
    public String id() {
        return id;
    }

    /**
     * Value of every sound that has no setting in this mode.
     */
    public SoundTweak baseline() {
        return baseline;
    }
}
