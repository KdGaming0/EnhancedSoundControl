package com.github.kdgaming0.enhancedsoundcontrol.ui;

public final class Palette {

    /**
     * Amber. Edited values, the selected row, chosen dropdown options, finder markers.
     */
    public static final int ACCENT = 0xFFFFB020;
    /**
     * Soft red, for a destructive action under the mouse or keyboard focus (Reset all).
     */
    public static final int DANGER = 0xFFFF6B6B;

    /**
     * Titles, sound names, selected option text, active icons.
     */
    public static final int TEXT = 0xFFFFFFFF;
    /**
     * Labels and dropdown text.
     */
    public static final int TEXT_SECONDARY = 0xFFE0E0E0;
    /**
     * Heard lines, status lines, disabled icons (vanilla's disabled button label colour) and quiet borders.
     */
    public static final int TEXT_MUTED = 0xFFA0A0A0;
    /**
     * Sound ids and hints.
     */
    public static final int TEXT_FAINT = 0xFF808080;

    /**
     * A card's fill: the two columns of the sound menu.
     */
    public static final int CARD = 0xA0000000;
    /**
     * A card's 1px border.
     */
    public static final int CARD_BORDER = 0x30FFFFFF;
    /**
     * The inside of a closed dropdown and the search box: translucent, so it sits lighter on the card.
     */
    public static final int FIELD = 0x80000000;
    /**
     * An open dropdown's popup.
     */
    public static final int POPUP = 0xF0101010;
    /**
     * Drawn over a hovered row.
     */
    public static final int HOVER = 0x20FFFFFF;
    /**
     * Drawn over a highlighted dropdown option.
     */
    public static final int SELECTED = 0x40FFFFFF;
    /**
     * A 1px line separating a header row (the view tabs) from what's below it.
     */
    public static final int DIVIDER = 0x50FFFFFF;
    /**
     * The faint line between list rows.
     */
    public static final int ROW_LINE = 0x18FFFFFF;
    /**
     * The unfilled part of a slider's track.
     */
    public static final int TRACK = 0x40FFFFFF;
    /**
     * A badge's background (e.g. [Vol 50%] on a row).
     */
    public static final int PILL = 0x30FFFFFF;
    /**
     * A warning badge's background ([Muted]); its text is {@link #DANGER}.
     */
    public static final int MUTED_PILL = 0x60801818;

    /**
     * A list's scroll thumb (drawn with no track).
     */
    public static final int SCROLL_THUMB = 0x60FFFFFF;
    /**
     * The scroll thumb while hovered or dragged.
     */
    public static final int SCROLL_THUMB_ACTIVE = 0xA0FFFFFF;

    private Palette() {
    }

    /**
     * {@code color} without its alpha, for drawing code that applies its own (e.g. a fade).
     */
    public static int rgb(int color) {
        return color & 0xFFFFFF;
    }
}
