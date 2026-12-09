package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundEntry;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundMode;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundScope;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundTweak;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The badges on an edited row, e.g. [Vol 50%] [Freq 10%] [2 islands], or [Muted] for 0% volume; the values
 * are what plays on the current island.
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
     * @param island the island the player is on, or null off SkyBlock. Its override, when the sound has one,
     *               is what plays here, so the Vol/Freq/Muted badges show it instead of the Everywhere value.
     *               Off SkyBlock island values don't apply, so the island count is left out (the detail panel
     *               mentions them instead)
     */
    public static List<Badge> of(@Nullable SoundEntry entry, SoundMode mode, @Nullable SoundScope island) {
        if (entry == null || entry.isEmpty()) {
            return List.of();
        }
        List<Badge> badges = new ArrayList<>(3);
        SoundTweak here = island != null ? entry.islands().get(island.island()) : null;
        SoundTweak shown = here != null ? here : entry.everywhere();
        if (shown != null) {
            SoundTweak baseline = mode.baseline();
            if (shown.volume() == 0) {
                badges.add(new Badge(text("enhancedsoundcontrol.menu.summary.muted"), true));
            } else {
                if (shown.volume() != baseline.volume()) {
                    badges.add(new Badge(text("enhancedsoundcontrol.menu.summary.volume", shown.volume()), false));
                }
                if (shown.frequency() != baseline.frequency()) {
                    badges.add(new Badge(text("enhancedsoundcontrol.menu.summary.frequency", shown.frequency()),
                            false));
                }
            }
        }
        int islands = entry.islands().size();
        if (island != null && islands > 0) {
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
