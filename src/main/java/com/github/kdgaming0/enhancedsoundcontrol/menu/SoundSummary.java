package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundEntry;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundMode;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundTweak;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The short text on the right of an edited row, e.g. "Vol 50% · Freq 10% · 2 islands".
 */
public final class SoundSummary {

    private static final String SEPARATOR = " · ";

    private SoundSummary() {
    }

    /**
     * Empty when the sound has no settings in the mode.
     */
    public static String of(@Nullable SoundEntry entry, SoundMode mode) {
        if (entry == null || entry.isEmpty()) {
            return "";
        }
        List<String> parts = new ArrayList<>(3);
        SoundTweak everywhere = entry.everywhere();
        if (everywhere != null) {
            SoundTweak baseline = mode.baseline();
            if (everywhere.volume() != baseline.volume()) {
                parts.add(Component.translatable("enhancedsoundcontrol.menu.summary.volume", everywhere.volume()).getString());
            }
            if (everywhere.frequency() != baseline.frequency()) {
                parts.add(Component.translatable("enhancedsoundcontrol.menu.summary.frequency", everywhere.frequency()).getString());
            }
        }
        int islands = entry.islands().size();
        if (islands > 0) {
            parts.add(Component.translatable(islands == 1
                    ? "enhancedsoundcontrol.menu.summary.island"
                    : "enhancedsoundcontrol.menu.summary.islands", islands).getString());
        }
        return String.join(SEPARATOR, parts);
    }
}
