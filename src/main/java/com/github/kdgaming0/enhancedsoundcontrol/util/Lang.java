package com.github.kdgaming0.enhancedsoundcontrol.util;

import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

/**
 * Translation lookups for the mod's user-facing text, all under the
 * {@code enhancedsoundcontrol.gui.} key prefix.
 *
 * <p>Lives in {@code util} rather than {@code gui} so the sound package can
 * format its own summaries without depending on the GUI package.
 *
 * <p>Use {@link #text} wherever a {@link Component} is accepted (it re-resolves
 * if the player switches language) and {@link #get} only where a raw String is
 * needed for measuring or truncation. Both are cheap map lookups, but callers
 * on a per-frame path should still cache the result the way the surrounding
 * code already does.
 */
public final class Lang {

    private static final String PREFIX = "enhancedsoundcontrol.gui.";

    private Lang() {
    }

    public static String get(String key, Object... args) {
        return I18n.get(PREFIX + key, args);
    }

    public static Component text(String key, Object... args) {
        return Component.translatable(PREFIX + key, args);
    }
}
