package com.github.kdgaming0.enhancedsoundcontrol.config;

import eu.midnightdust.lib.config.MidnightConfig;

/**
 * Mod settings, stored and edited by MidnightLib (config/enhancedsoundcontrol.json).
 */
public class EnhancedSoundControlConfig extends MidnightConfig {
    public static final String CATEGORY_GENERAL = "general";

    @Entry(category = CATEGORY_GENERAL)
    public static boolean modEnabled = true;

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
