package com.github.kdgaming0.enhancedsoundcontrol.config;

import eu.midnightdust.lib.config.MidnightConfig;

/** Mod settings, stored and edited by MidnightLib (config/enhancedsoundcontrol.json). */
public class ModConfig extends MidnightConfig {

    @Entry public static boolean modEnabled = true;
    @Entry public static boolean liveUpdateRecentList = true;
    @Entry public static boolean stripMinecraftNamespace = true;
    @Entry public static boolean reRollLoopingSounds = false;
    @Entry public static boolean requireModifierKey = false;
    @Entry(isSlider = true, min = 10, max = 50) public static int recentListSize = 20;
}
