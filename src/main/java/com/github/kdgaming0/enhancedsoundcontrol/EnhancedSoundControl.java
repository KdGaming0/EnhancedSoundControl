package com.github.kdgaming0.enhancedsoundcontrol;

import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig;
import com.github.kdgaming0.enhancedsoundcontrol.finder.SoundFinder;
import com.github.kdgaming0.enhancedsoundcontrol.heard.PlayLog;
import com.github.kdgaming0.enhancedsoundcontrol.heard.PlayRecorder;
import com.github.kdgaming0.enhancedsoundcontrol.island.IslandTracker;
import com.github.kdgaming0.enhancedsoundcontrol.island.VisitedIslands;
import com.github.kdgaming0.enhancedsoundcontrol.menu.SoundMenu;
import com.github.kdgaming0.enhancedsoundcontrol.menu.WelcomeNotice;
import com.github.kdgaming0.enhancedsoundcontrol.playback.SoundPlayback;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundSettingsStore;
import eu.midnightdust.lib.config.MidnightConfig;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;

/**
 * The mod's shared core: the long-lived singletons, and what happens on each client event. The loader entry
 * points ({@code loader.FabricEntrypoint}, {@code loader.NeoForgeEntrypoint}) only subscribe to their loader's
 * events and call the handlers here.
 */
public final class EnhancedSoundControl {

    public static final String MOD_ID = "enhancedsoundcontrol";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final SoundSettingsStore SOUND_SETTINGS =
            new SoundSettingsStore(Platform.configDir().resolve(MOD_ID + ".tweaks.json"));
    public static final PlayLog PLAY_LOG = new PlayLog();
    public static final SoundFinder SOUND_FINDER = new SoundFinder(PLAY_LOG);
    public static final VisitedIslands VISITED_ISLANDS =
            new VisitedIslands(Platform.configDir().resolve(MOD_ID + ".islands.json"));
    public static final IslandTracker ISLANDS = new IslandTracker(VISITED_ISLANDS);

    private static boolean recorderAdded;

    private EnhancedSoundControl() {
    }

    /**
     * Loads the config and saved settings. Called once from the entry point, before any event fires.
     */
    public static void init() {
        boolean configExisted = Files.exists(Platform.configDir().resolve(MOD_ID + ".json"));
        MidnightConfig.register(MOD_ID, ModConfig.class);
        WelcomeNotice.init(configExisted);
        SOUND_SETTINGS.load();
        VISITED_ISLANDS.load();
        ISLANDS.register();
    }

    /**
     * Once the sound manager exists (client started, or the first tick), record every sound play.
     */
    public static void onClientStarted(Minecraft client) {
        if (!recorderAdded) {
            recorderAdded = true;
            client.getSoundManager().addListener(new PlayRecorder(PLAY_LOG));
        }
    }

    public static void onStartTick(Minecraft client) {
        SoundMenu.onStartTick(client);
    }

    public static void onEndTick(Minecraft client) {
        WelcomeNotice.tick(client);
        SOUND_SETTINGS.tick();
        SoundPlayback.tick(client);
        SoundMenu.onEndTick(client);
    }

    public static void onDisconnect() {
        PLAY_LOG.clearPlays();
        SOUND_FINDER.stop();
        WelcomeNotice.onDisconnect();
        ISLANDS.onDisconnect();
    }

    /**
     * A new client level also comes with each Hypixel server switch, where every island is the same dimension.
     */
    public static void onLevelChange() {
        PLAY_LOG.clearPlays();
        SOUND_FINDER.stop();
    }

    public static void onClientStopping() {
        SOUND_SETTINGS.saveIfDirty();
    }
}
