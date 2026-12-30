package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.github.kdgaming0.enhancedsoundcontrol.heard.HeardSound;
import com.github.kdgaming0.enhancedsoundcontrol.heard.PlayDescription;
import com.github.kdgaming0.enhancedsoundcontrol.heard.SoundPlay;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

import static com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl.PLAY_LOG;

/**
 * When and where one sound last played, in words. They are only made again when something in them changes, so
 * they can be asked for every frame.
 */
final class HeardText {

    /**
     * Whether a sound without a position says so, instead of saying nothing.
     */
    private final boolean saysNoPosition;

    private long seconds = -1;
    private @Nullable SoundPlay whenPlay;
    private Component when = CommonComponents.EMPTY;

    private int world = -1;
    private @Nullable SoundPlay wherePlay;
    private @Nullable Vec3 from;
    private Component where = CommonComponents.EMPTY;

    HeardText(boolean saysNoPosition) {
        this.saysNoPosition = saysNoPosition;
    }

    /**
     * "×12 · 3s ago".
     */
    Component when(HeardSound heard) {
        SoundPlay last = heard.last();
        long now = Util.getMillis();
        long secondsAgo = (now - last.time()) / 1000;
        if (whenPlay != last || seconds != secondsAgo) {
            whenPlay = last;
            seconds = secondsAgo;
            when = Component.literal(PlayDescription.when(heard, now));
        }
        return when;
    }

    /**
     * "4 blocks NE · near Cow", seen from where the player is now.
     */
    Component where(HeardSound heard) {
        SoundPlay last = heard.last();
        Player player = Minecraft.getInstance().player;
        Vec3 position = player != null ? player.position() : null;
        if (wherePlay != last || world != PLAY_LOG.world() || !Objects.equals(from, position)) {
            wherePlay = last;
            world = PLAY_LOG.world();
            from = position;
            where = Component.literal(saysNoPosition
                    ? PlayDescription.describe(last, player)
                    : PlayDescription.describeInList(last, player));
        }
        return where;
    }
}
