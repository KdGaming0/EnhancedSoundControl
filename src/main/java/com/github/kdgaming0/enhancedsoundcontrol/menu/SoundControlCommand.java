package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;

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

    /**
     * The command tree, for any command source: Fabric's client commands and NeoForge's use different ones.
     */
    public static <S> LiteralArgumentBuilder<S> create() {
        return LiteralArgumentBuilder.<S>literal(COMMAND)
                .executes(context -> {
                    SoundMenu.requestOpen();
                    return 1;
                })
                .then(LiteralArgumentBuilder.<S>literal(CONFIG_SUBCOMMAND).executes(context -> {
                    SoundMenu.requestOpenSettings();
                    return 1;
                }));
    }
}
