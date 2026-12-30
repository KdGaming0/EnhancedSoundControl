package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundEntry;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundMode;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundScope;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundTweak;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.StringJoiner;

/**
 * What a row says about an edited sound, e.g. "Vol 50% · 2 islands", or "Muted" for 0% volume. The values are
 * what plays on the current island.
 */
final class SoundSummary {

    private static final String SEPARATOR = " · ";

    private SoundSummary() {
    }

    /**
     * Empty when the sound has no settings in the mode.
     *
     * @param island the island the player is on, or null off SkyBlock. Its override, when the sound has one,
     *               is what plays here, so its values are shown instead of the Everywhere ones. Off SkyBlock
     *               island values don't apply, so the island count is left out (the detail cards mention them)
     */
    static Component of(SoundEntry entry, SoundMode mode, @Nullable SoundScope island) {
        StringJoiner parts = new StringJoiner(SEPARATOR);
        SoundTweak here = island != null ? entry.islands().get(island.island()) : null;
        SoundTweak shown = here != null ? here : entry.everywhere();
        if (shown != null) {
            SoundTweak baseline = mode.baseline();
            if (shown.volume() == 0) {
                parts.add(text("muted"));
            } else {
                if (shown.volume() != baseline.volume()) {
                    parts.add(text("volume", shown.volume()));
                }
                if (shown.frequency() != baseline.frequency()) {
                    parts.add(text("frequency", shown.frequency()));
                }
            }
        }
        int islands = entry.islands().size();
        if (island != null && islands > 0) {
            parts.add(text(islands == 1 ? "island" : "islands", islands));
        }
        return parts.length() == 0 ? CommonComponents.EMPTY : Component.literal(parts.toString());
    }

    private static String text(String key, Object... args) {
        return SoundMenuScreen.text("summary." + key, args).getString();
    }
}
