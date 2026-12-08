package com.github.kdgaming0.enhancedsoundcontrol;

import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundSettingsStore;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EnhancedSoundControl implements ClientModInitializer {

    public static final String MOD_ID = "enhancedsoundcontrol";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final SoundSettingsStore SOUND_SETTINGS =
            new SoundSettingsStore(FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ".tweaks.json"));

    @Override
    public void onInitializeClient() {
        SOUND_SETTINGS.load();
        ClientTickEvents.END_CLIENT_TICK.register(client -> SOUND_SETTINGS.tick());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> SOUND_SETTINGS.saveIfDirty());
    }
}
