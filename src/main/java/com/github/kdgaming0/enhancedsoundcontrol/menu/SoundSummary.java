package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundEntry;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundMode;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundTweak;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The badges on an edited row, e.g. [Vol 50%] [Freq 10%] [2 islands], or [Muted] for 0% volume.
 */
public final class SoundSummary {

    /**
     * One badge; {@code muted} draws it as a warning.
     */
    public record Badge(String text, boolean muted) {
    }

    private SoundSummary() {
    }

    /**
     * Empty when the sound has no settings in the mode.
     *
     * @param showIslands whether to add the island count; off SkyBlock island values don't apply, so the
     *                    badge would only confuse (the detail panel mentions them instead)
     */
    public static List<Badge> of(@Nullable SoundEntry entry, SoundMode mode, boolean showIslands) {
        if (entry == null || entry.isEmpty()) {
            return List.of();
        }
        List<Badge> badges = new ArrayList<>(3);
        SoundTweak everywhere = entry.everywhere();
        if (everywhere != null) {
            SoundTweak baseline = mode.baseline();
            if (everywhere.volume() == 0) {
                badges.add(new Badge(text("enhancedsoundcontrol.menu.summary.muted"), true));
            } else {
                if (everywhere.volume() != baseline.volume()) {
                    badges.add(new Badge(text("enhancedsoundcontrol.menu.summary.volume", everywhere.volume()), false));
                }
                if (everywhere.frequency() != baseline.frequency()) {
                    badges.add(new Badge(text("enhancedsoundcontrol.menu.summary.frequency", everywhere.frequency()),
                            false));
                }
            }
        }
        int islands = entry.islands().size();
        if (showIslands && islands > 0) {
            badges.add(new Badge(text(islands == 1
                    ? "enhancedsoundcontrol.menu.summary.island"
                    : "enhancedsoundcontrol.menu.summary.islands", islands), false));
        }
        return List.copyOf(badges);
    }

    private static String text(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }
}
