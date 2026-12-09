package com.github.kdgaming0.enhancedsoundcontrol.ui;

import net.minecraft.client.gui.Font;

/**
 * Small text helpers shared by the menu's widgets.
 */
public final class Text {

    private static final String ELLIPSIS = "…";

    private Text() {
    }

    /**
     * Returns {@code text}, cut and ending in "…" when it is wider than {@code maxWidth}.
     */
    public static String ellipsize(Font font, String text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        return font.plainSubstrByWidth(text, Math.max(0, maxWidth - font.width(ELLIPSIS))) + ELLIPSIS;
    }
}
