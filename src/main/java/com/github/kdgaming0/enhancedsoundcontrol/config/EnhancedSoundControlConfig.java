package com.github.kdgaming0.enhancedsoundcontrol.config;

import eu.midnightdust.lib.config.MidnightConfig;

public class EnhancedSoundControlConfig extends MidnightConfig {
    public static final String CATEGORY_GENERAL = "general";

    @Entry(category = CATEGORY_GENERAL)
    public static boolean modEnabled = true;

    /**
     * Flips the whole mod between its two profiles: off, sounds play unless you
     * change them; on, sounds are muted unless you allow them. Read on the sound
     * engine's threads via SoundTweaks, and toggled from the sound menu's mode
     * button as well as from here.
     */
    @Entry(category = CATEGORY_GENERAL)
    public static boolean silentMode = false;

    @Entry(category = CATEGORY_GENERAL)
    public static boolean liveUpdateRecentList = false;

    @Entry(category = CATEGORY_GENERAL)
    public static boolean stripMinecraftNamespace = true;

    @Entry(category = CATEGORY_GENERAL)
    public static boolean reRollLoopingSounds = false;

    @Entry(category = CATEGORY_GENERAL)
    public static boolean requireModifierKey = false;

    @Entry(category = CATEGORY_GENERAL, isSlider = true, min = 10, max = 50)
    public static int recentListSize = 20;
}
