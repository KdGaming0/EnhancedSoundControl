package com.github.kdgaming0.enhancedsoundcontrol.config;

import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundMode;
import eu.midnightdust.lib.config.MidnightConfig;

public class ModConfig extends MidnightConfig {


    @Entry
    public static boolean modEnabled = true;

    @Entry
    public static boolean silentMode = false;

    @Entry
    public static ListedVolumeBase listedVolumeBase = ListedVolumeBase.VANILLA_SLIDERS;

    @Entry
    public static boolean reRollLoopingSounds = true;

    public enum ListedVolumeBase {
        /**
         * 50% is half of what the vanilla Master and category sliders give.
         */
        VANILLA_SLIDERS,
        /**
         * 50% is half of Master; the category sliders are ignored.
         */
        MASTER_ONLY,
        /**
         * 50% is half of full volume, whatever the vanilla sliders say.
         */
        NONE
    }

    public static SoundMode activeMode() {
        return silentMode ? SoundMode.SILENT : SoundMode.NORMAL;
    }

    public static void setActiveMode(SoundMode mode) {
        silentMode = mode == SoundMode.SILENT;
        MidnightConfig.write(EnhancedSoundControl.MOD_ID);
    }
}
