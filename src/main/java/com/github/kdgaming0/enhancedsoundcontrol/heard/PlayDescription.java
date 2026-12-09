package com.github.kdgaming0.enhancedsoundcontrol.heard;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import static com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl.PLAY_LOG;

/**
 * Words for where a sound played, seen from the player now: "4 blocks NE · near Cow", "block: Oak Door",
 * "at you · holding Hyperion" or "no position". Context is a hint: an entity is only "near".
 */
public final class PlayDescription {

    private static final String SEPARATOR = " · ";
    private static final String[] DIRECTIONS = {"n", "ne", "e", "se", "s", "sw", "w", "nw"};
    private static final long SECOND = 1000;
    private static final long MINUTE = 60 * SECOND;
    private static final long HOUR = 60 * MINUTE;
    /**
     * A play this recent reads "just now" and gets the list's just-played dot.
     */
    public static final long JUST_NOW_MS = 2 * SECOND;

    private PlayDescription() {
    }

    /**
     * "×12 · 3s ago · 4 blocks NE · near Cow": how often, how long ago, and where it last played.
     */
    public static String summarize(HeardSound heard, @Nullable Player player, long now) {
        return join(when(heard, now), describe(heard.last(), player));
    }

    /**
     * "×12 · 3s ago": how often and how long ago.
     */
    public static String when(HeardSound heard, long now) {
        return text("enhancedsoundcontrol.heard.count", heard.count()) + SEPARATOR + ago(now - heard.last().time());
    }

    /**
     * Joins two descriptions with the separator, skipping an empty one.
     */
    public static String join(String first, String second) {
        return first.isEmpty() ? second : second.isEmpty() ? first : first + SEPARATOR + second;
    }

    public static boolean isJustNow(HeardSound heard, long now) {
        return now - heard.last().time() < JUST_NOW_MS;
    }

    private static String ago(long millis) {
        if (millis < JUST_NOW_MS) {
            return text("enhancedsoundcontrol.heard.just_now");
        }
        if (millis < MINUTE) {
            return text("enhancedsoundcontrol.heard.seconds_ago", Math.max(0, millis / SECOND));
        }
        if (millis < HOUR) {
            return text("enhancedsoundcontrol.heard.minutes_ago", millis / MINUTE);
        }
        return text("enhancedsoundcontrol.heard.hours_ago", millis / HOUR);
    }

    /**
     * {@link #describe} for a list row: empty instead of "no position", which would fill every music and
     * UI row while saying nothing useful there (the detail panel still says it).
     */
    public static String describeInList(SoundPlay play, @Nullable Player player) {
        return play.position() == null ? "" : describe(play, player);
    }

    public static String describe(SoundPlay play, @Nullable Player player) {
        PlayContext context = play.context();
        if (play.position() == null) {
            return text("enhancedsoundcontrol.heard.no_position");
        }

        List<String> parts = new ArrayList<>(2);
        if (context.atPlayer()) {
            parts.add(text("enhancedsoundcontrol.heard.at_you"));
            if (context.heldItem() != null) {
                parts.add(text("enhancedsoundcontrol.heard.holding", context.heldItem()));
            }
            return String.join(SEPARATOR, parts);
        }

        if (player != null && PLAY_LOG.isHere(play)) {
            parts.add(where(play.position(), player.position()));
        }
        if (context.nearEntity() != null) {
            parts.add(text("enhancedsoundcontrol.heard.near", context.nearEntity()));
        } else if (context.block() != null) {
            parts.add(text("enhancedsoundcontrol.heard.block", context.block()));
        }
        return String.join(SEPARATOR, parts);
    }

    /**
     * Distance and compass direction from {@code from} to {@code to}, e.g. "4 blocks NE".
     */
    private static String where(Vec3 to, Vec3 from) {
        double dx = to.x - from.x;
        double dz = to.z - from.z;
        long blocks = Math.round(to.distanceTo(from));
        double bearing = Math.toDegrees(Math.atan2(dx, -dz));
        String direction = DIRECTIONS[Math.floorMod(Math.round(bearing / 45.0), DIRECTIONS.length)];
        return text("enhancedsoundcontrol.heard.distance", blocks,
                Component.translatable("enhancedsoundcontrol.direction." + direction));
    }

    private static String text(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }
}
