package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig;
import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig.Notice;
import eu.midnightdust.lib.config.MidnightConfig;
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

    public static void init(boolean configExisted) {
        if (ModConfig.notice == Notice.UNDECIDED) {
            ModConfig.notice = configExisted ? Notice.UPDATE : Notice.WELCOME;
            MidnightConfig.write(EnhancedSoundControl.MOD_ID);
        }
    }

    public static void onDisconnect() {
        calmTicks = 0;
        postedThisConnection = false;
    }

    public static void menuOpened() {
        if (ModConfig.notice != Notice.DONE) {
            ModConfig.notice = Notice.DONE;
            MidnightConfig.write(EnhancedSoundControl.MOD_ID);
        }
    }

    public static void tick(Minecraft client) {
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
        Component hover = Component.translatable("enhancedsoundcontrol.notice.open")
                .append("\n")
                .append(Component.literal(COMMAND).withStyle(ChatFormatting.GRAY));

        Component button = Component.literal("[")
                .append(Component.translatable("enhancedsoundcontrol.notice.button"))
                .append("]")
                .withStyle(style -> style
                        .withColor(ChatFormatting.GREEN)
                        .withBold(true)
                        .withClickEvent(new ClickEvent.RunCommand(COMMAND))
                        .withHoverEvent(new HoverEvent.ShowText(hover)));

        Component shortcut = SoundMenu.shortcut().copy().withStyle(ChatFormatting.YELLOW);

        return Component.empty()
                .append(divider())
                .append("\n")
                .append(Component.literal("♪ ").withStyle(ChatFormatting.AQUA))
                .append(Component.translatable(key + ".title").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD))
                .append("\n")
                .append(Component.translatable(key + ".text").withStyle(ChatFormatting.GRAY))
                .append("\n\n")
                .append(button)
                .append("  ")
                .append(Component.translatable("enhancedsoundcontrol.notice.press", shortcut)
                        .withStyle(ChatFormatting.GRAY))
                .append("\n")
                .append(divider());
    }

    private static Component divider() {
        return Component.literal(" ".repeat(60))
                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.STRIKETHROUGH);
    }
}
