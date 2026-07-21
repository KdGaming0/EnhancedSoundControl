package com.github.kdgaming0.enhancedsoundcontrol;

import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig;
import com.github.kdgaming0.enhancedsoundcontrol.gui.SoundControlScreen;
import com.github.kdgaming0.enhancedsoundcontrol.sound.RecentSounds;
import com.github.kdgaming0.enhancedsoundcontrol.sound.SoundTweaks;
import eu.midnightdust.lib.config.MidnightConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Client entry point: config init, recent-sound recording, tweak persistence, /soundcontrol. */
public class EnhancedSoundControl implements ClientModInitializer {

    public static final String MOD_ID = "enhancedsoundcontrol";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        MidnightConfig.init(MOD_ID, ModConfig.class);
        SoundTweaks.load();

        // Vanilla notifies SoundEventListeners for every sound that starts playing.
        ClientLifecycleEvents.CLIENT_STARTED.register(client ->
                client.getSoundManager().addListener((instance, soundSet, range) ->
                        RecentSounds.record(instance.getIdentifier(), instance.getSource())));

        ClientTickEvents.END_CLIENT_TICK.register(client -> SoundTweaks.tick());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> SoundTweaks.saveIfDirty());

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommands.literal("soundcontrol")
                        .executes(context -> {
                            Minecraft.getInstance().schedule(() ->
                                    Minecraft.getInstance().setScreen(new SoundControlScreen()));
                            return 1;
                        })));
    }
}
