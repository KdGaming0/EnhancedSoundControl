package com.github.kdgaming0.enhancedsoundcontrol.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * A small label on a tinted background, e.g. a row's [Vol 50%] or the detail header's category.
 */
public final class Pill {

    public static final int PADDING_X = 3;

    private Pill() {
    }

    public static int width(Font font, String text) {
        return font.width(text) + 2 * PADDING_X;
    }

    /**
     * Draws a pill with its left edge at {@code x} and its text on the line at {@code textY}.
     *
     * @param warning a warning pill ([Muted]): red text on a red tint
     * @return the pill's width
     */
    public static int draw(GuiGraphicsExtractor graphics, Font font, String text, int x, int textY, boolean warning) {
        return draw(graphics, font, text, x, textY, warning, width(font, text));
    }

    public static int draw(GuiGraphicsExtractor graphics, Font font, String text, int x, int textY,
                           boolean warning, int width) {
        graphics.fill(x, textY - 2, x + width, textY + font.lineHeight, warning ? Palette.MUTED_PILL : Palette.PILL);
        graphics.text(font, text, x + PADDING_X, textY, warning ? Palette.DANGER : Palette.TEXT_SECONDARY, false);
        return width;
    }
}
