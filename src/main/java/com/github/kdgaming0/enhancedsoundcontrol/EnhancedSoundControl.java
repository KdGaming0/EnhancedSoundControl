package com.github.kdgaming0.enhancedsoundcontrol;

import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig;
import com.github.kdgaming0.enhancedsoundcontrol.finder.FinderHud;
import com.github.kdgaming0.enhancedsoundcontrol.finder.SoundFinder;
import com.github.kdgaming0.enhancedsoundcontrol.heard.PlayLog;
import com.github.kdgaming0.enhancedsoundcontrol.heard.PlayRecorder;
import com.github.kdgaming0.enhancedsoundcontrol.island.IslandTracker;
import com.github.kdgaming0.enhancedsoundcontrol.island.VisitedIslands;
import com.github.kdgaming0.enhancedsoundcontrol.menu.SoundControlCommand;
import com.github.kdgaming0.enhancedsoundcontrol.menu.SoundMenu;
import com.github.kdgaming0.enhancedsoundcontrol.menu.WelcomeNotice;
import com.github.kdgaming0.enhancedsoundcontrol.playback.SoundPlayback;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundSettingsStore;
import eu.midnightdust.lib.config.MidnightConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;

public class EnhancedSoundControl implements ClientModInitializer {

    public static final String MOD_ID = "enhancedsoundcontrol";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final SoundSettingsStore SOUND_SETTINGS =
            new SoundSettingsStore(FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ".tweaks.json"));
    public static final PlayLog PLAY_LOG = new PlayLog();
    public static final SoundFinder SOUND_FINDER = new SoundFinder(PLAY_LOG);
    public static final VisitedIslands VISITED_ISLANDS =
            new VisitedIslands(FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ".islands.json"));
    public static final IslandTracker ISLANDS = new IslandTracker(VISITED_ISLANDS);

    @Override
    public void onInitializeClient() {
        boolean configExisted = Files.exists(FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ".json"));
        MidnightConfig.register(EnhancedSoundControl.MOD_ID, ModConfig.class);
        WelcomeNotice.register(configExisted);
        SOUND_SETTINGS.load();
        VISITED_ISLANDS.load();
        ISLANDS.register();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            SOUND_SETTINGS.tick();
            SoundPlayback.tick(client);
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> SOUND_SETTINGS.saveIfDirty());
        SoundMenu.register();
        SoundControlCommand.register();

        ClientLifecycleEvents.CLIENT_STARTED.register(client ->
                client.getSoundManager().addListener(new PlayRecorder(PLAY_LOG)));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            PLAY_LOG.clearPlays();
            SOUND_FINDER.stop();
        });
        // A new level also comes with each Hypixel server switch, where every island is the same dimension.
        ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, level) -> {
            PLAY_LOG.clearPlays();
            SOUND_FINDER.stop();
        });
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, FinderHud.ID, new FinderHud(SOUND_FINDER));
    }
}
