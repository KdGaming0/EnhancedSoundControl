package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig;
import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig.Notice;
import eu.midnightdust.lib.config.MidnightConfig;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;

/**
 * The chat message that tells a new player how to open the sound menu, or someone updating from an older
 * version what changed. Which one is decided on the first launch with this version: a config file that was
 * already there means an update.
 *
 * <p>It is posted once per connection, after the player has spent {@link #CALM_TICKS} in the world with no
 * screen open, so it lands after a server's join messages instead of between them. It counts as read once
 * the sound menu opens, by any route; until then it comes back on each join, at most {@link #MAX_SHOWS} times.
 */
public final class WelcomeNotice {

    private static final int CALM_TICKS = 100;
    private static final int MAX_SHOWS = 3;
    private static final String COMMAND = "/soundcontrol";

    private static int calmTicks;
    private static boolean postedThisConnection;

    private WelcomeNotice() {
    }

    public static void register(boolean configExisted) {
        if (ModConfig.notice == Notice.UNDECIDED) {
            ModConfig.notice = configExisted ? Notice.UPDATE : Notice.WELCOME;
            MidnightConfig.write(EnhancedSoundControl.MOD_ID);
        }
        ClientTickEvents.END_CLIENT_TICK.register(WelcomeNotice::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            calmTicks = 0;
            postedThisConnection = false;
        });
    }

    public static void menuOpened() {
        if (ModConfig.notice != Notice.DONE) {
            ModConfig.notice = Notice.DONE;
            MidnightConfig.write(EnhancedSoundControl.MOD_ID);
        }
    }

    private static void tick(Minecraft client) {
        if (ModConfig.notice == Notice.DONE || postedThisConnection) {
            return;
        }
        if (client.player == null || client.gui.screen() != null) {
            calmTicks = 0;
            return;
        }
        if (++calmTicks < CALM_TICKS) {
            return;
        }
        postedThisConnection = true;
        String key = ModConfig.notice == Notice.UPDATE ? "enhancedsoundcontrol.notice.update" : "enhancedsoundcontrol.notice.welcome";
        client.player.sendSystemMessage(message(key));
        if (++ModConfig.noticeShown >= MAX_SHOWS) {
            ModConfig.notice = Notice.DONE;
        }
        MidnightConfig.write(EnhancedSoundControl.MOD_ID);
    }

    private static Component message(String key) {
        Component shortcut = SoundMenu.shortcut().copy().withStyle(ChatFormatting.WHITE);
        Component link = Component.literal(COMMAND).withStyle(style -> style
                .withColor(ChatFormatting.AQUA)
                .withUnderlined(true)
                .withClickEvent(new ClickEvent.RunCommand(COMMAND))
                .withHoverEvent(new HoverEvent.ShowText(Component.translatable("enhancedsoundcontrol.notice.open"))));
        return Component.empty()
                .append(Component.translatable(key + ".title").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append("\n")
                .append(Component.translatable(key + ".text", shortcut, link).withStyle(ChatFormatting.GRAY));
    }
}
