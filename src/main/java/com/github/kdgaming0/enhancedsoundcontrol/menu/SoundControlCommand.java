package com.github.kdgaming0.enhancedsoundcontrol.menu;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;

/**
 * {@code /soundcontrol} opens the sound menu and {@code /soundcontrol config} the settings. Both only
 * request the screen from {@link SoundMenu}: chat closes itself after the command, which would close a
 * screen opened here.
 */
public final class SoundControlCommand {

    private static final String COMMAND = "soundcontrol";
    private static final String CONFIG_SUBCOMMAND = "config";

    private SoundControlCommand() {
    }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) ->
                dispatcher.register(ClientCommands.literal(COMMAND)
                        .executes(context -> {
                            SoundMenu.requestOpen();
                            return 1;
                        })
                        .then(ClientCommands.literal(CONFIG_SUBCOMMAND).executes(context -> {
                            SoundMenu.requestOpenSettings();
                            return 1;
                        }))));
    }
}
