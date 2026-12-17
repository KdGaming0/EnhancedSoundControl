package com.github.kdgaming0.enhancedsoundcontrol.compat;

//? if fabric {
import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig;
import org.polyfrost.oneconfig.api.toggle.v1.ModToggle;

import static com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl.MOD_ID;

public final class OneConfigModToggle implements ModToggle {

    @Override
    public boolean isEnabled() {
        return ModConfig.modEnabled;
    }

    @Override
    public void setEnabled(boolean enabled) {
        ModConfig.modEnabled = enabled;
        ModConfig.write(MOD_ID);
    }
}
//?}
