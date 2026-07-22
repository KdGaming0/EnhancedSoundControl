package com.github.kdgaming0.enhancedsoundcontrol;

import com.github.kdgaming0.enhancedsoundcontrol.config.EnhancedSoundControlConfig;
import com.github.kdgaming0.enhancedsoundcontrol.gui.SoundControlScreen;
import com.github.kdgaming0.enhancedsoundcontrol.hypixel.HypixelLocation;
import com.github.kdgaming0.enhancedsoundcontrol.hypixel.SkyBlockIslands;
import com.github.kdgaming0.enhancedsoundcontrol.sound.RecentSounds;
import com.github.kdgaming0.enhancedsoundcontrol.sound.SoundTweaks;
import com.mojang.blaze3d.platform.InputConstants;
import eu.midnightdust.lib.config.MidnightConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client entry point: config init, recent-sound recording, tweak persistence, /soundcontrol.
 */
public class EnhancedSoundControl implements ClientModInitializer {

    public static final String MOD_ID = "enhancedsoundcontrol";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        MidnightConfig.init(MOD_ID, EnhancedSoundControlConfig.class);
        // Learned island names persist inside the tweaks file, so learning must
        // mark it dirty; wired here to keep hypixel free of a sound dependency.
        SkyBlockIslands.setOnLearned(SoundTweaks::islandNamesChanged);
        SoundTweaks.load();
        HypixelLocation.init();

        // Vanilla notifies SoundEventListeners for every sound that starts playing.
        ClientLifecycleEvents.CLIENT_STARTED.register(client ->
                client.getSoundManager().addListener((instance, soundSet, range) ->
                        RecentSounds.record(instance.getIdentifier(), instance.getSource())));

        // Two-key combo to open the menu: hold the modifier key, then press the open key.
        // Both halves are separate KeyMappings so each stays rebindable in the vanilla Controls screen.
        KeyMapping.Category keyCategory =
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
        KeyMapping openMenuModifier = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.enhancedsoundcontrol.open_menu_modifier",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, keyCategory));
        KeyMapping openMenu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.enhancedsoundcontrol.open_menu",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, keyCategory));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            SoundTweaks.tick();
            while (openMenu.consumeClick()) {
                if (!EnhancedSoundControlConfig.requireModifierKey || openMenuModifier.isDown()) {
                    Minecraft.getInstance().setScreen(new SoundControlScreen());
                }
            }
        });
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