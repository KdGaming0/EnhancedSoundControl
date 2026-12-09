package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

/**
 * Ways into the sound menu: the open key (N by default) and {@code /soundcontrol}.
 *
 * <p>Both only request the menu; it opens at the end of the client tick. A command runs while chat is
 * still open and chat closes itself right after, so opening the screen directly from the command would
 * be undone immediately. Funnelling the key through the same request keeps one code path.
 */
public final class SoundMenu {

    private static final String COMMAND = "soundcontrol";

    private static boolean openRequested;

    private SoundMenu() {
    }

    public static void register() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(EnhancedSoundControl.MOD_ID, "main"));
        KeyMapping openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key." + EnhancedSoundControl.MOD_ID + ".open_menu",
                InputConstants.Type.KEYBOARD, InputConstants.KEY_N, category));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) ->
                dispatcher.register(ClientCommands.literal(COMMAND).executes(context -> {
                    requestOpen();
                    return 1;
                })));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.consumeClick()) {
                requestOpen();
            }
            if (openRequested) {
                openRequested = false;
                client.gui.setScreen(new SoundMenuScreen());
            }
        });
    }

    public static void requestOpen() {
        openRequested = true;
    }
}
