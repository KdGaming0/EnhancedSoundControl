package com.github.kdgaming0.enhancedsoundcontrol.ui;

import com.daqem.uilib.api.widget.IWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

//? if >=26.4
//import org.lwjgl.sdl.SDLMouse;

/**
 * A flat slider over whole percents, 0 to {@code max}: a thin track filled in the accent colour up to a
 * small handle, with an optional tick (e.g. at 100%). Its label and number are drawn by the owner beside
 * it; the widget's own message ("Volume: 50%") is for narration. Vanilla still does the input (click,
 * drag, arrow keys) and maps the mouse over the width minus 4px each side, which the track matches.
 *
 * <p>It doesn't own its value: each frame it shows what {@code read} returns, except while the player
 * is dragging it, and each step of a drag (or arrow key) is passed to {@code write}. So a reset or a
 * newly selected sound shows up without the caller having to push values into it.
 */
public class PercentSlider extends AbstractSliderButton implements IWidget {

    /**
     * Returned by {@code read} when editing multiple scopes whose values disagree.
     */
    public static final int MIXED = -1;

    /**
     * Vanilla's inset of the value range from each side (half its 8px handle).
     */
    private static final int INSET = 4;
    private static final int TRACK_HEIGHT = 2;
    private static final int HANDLE_WIDTH = 4;
    private static final int HANDLE_HEIGHT = 10;
    private static final int MARK_HEIGHT = 6;

    private final String labelKey;
    private final int max;
    private final int mark;
    private final IntSupplier read;
    private final IntConsumer write;

    /**
     * The percent on display; MIN_VALUE until the first frame reads the real value, or {@link #MIXED}.
     */
    private int shown = Integer.MIN_VALUE;
    private boolean mixed;
    private boolean held;

    /**
     * @param labelKey translation key with one {@code %s} for the number, e.g. {@code "Volume: %s%%"}; narrated
     * @param mark     a percent to mark on the track with a tick, or -1 for none
     * @param read     called only while the slider is visible
     */
    public PercentSlider(int x, int y, int width, int height, String labelKey, int max, int mark,
                         IntSupplier read, IntConsumer write) {
        super(x, y, width, height, Component.empty(), 0);
        this.labelKey = labelKey;
        this.max = max;
        this.mark = mark;
        this.read = read;
        this.write = write;
    }

    private void show(int percent) {
        shown = percent;
        mixed = percent == MIXED;
        value = mixed ? (mark >= 0 ? (double) mark / max : 0.5) : (double) percent / max;
        updateMessage();
    }

    private int percentOf(double sliderValue) {
        return (int) Math.round(sliderValue * max);
    }

    /**
     * Whether the slider is currently displaying a mixed multi-scope state (before being dragged).
     */
    public boolean isMixed() {
        return mixed;
    }

    /**
     * The percent on display, following a drag as it happens.
     */
    public int shownPercent() {
        return percentOf(value);
    }

    @Override
            //? if <26.4 {
    public void extractWidgetRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (held && !Minecraft.getInstance().mouseHandler.isLeftPressed()) {
            held = false;
        }
        //?} else {
    /*public void extractWidgetRenderState(@NotNull GuiGraphicsExtractor graphics) {
        if (held && (SDLMouse.SDL_GetMouseState(null, null) & SDLMouse.SDL_BUTTON_LMASK) == 0) {
            held = false;
        }
    *///?}
        if (!held) {
            int stored = read.getAsInt();
            if (stored != shown) {
                show(stored);
            }
        }
        extractFlat(graphics);
        handleCursor(graphics);
    }

    private void extractFlat(GuiGraphicsExtractor graphics) {
        int left = getX() + INSET;
        int right = getRight() - INSET;
        int centerY = getY() + getHeight() / 2;
        int trackTop = centerY - TRACK_HEIGHT / 2;
        int handleX = left + (int) Math.round(value * (right - left));

        if (mixed) {
            graphics.fill(left, trackTop, right, trackTop + TRACK_HEIGHT, Palette.TRACK);
        } else {
            graphics.fill(left, trackTop, handleX, trackTop + TRACK_HEIGHT, Palette.ACCENT);
            graphics.fill(handleX, trackTop, right, trackTop + TRACK_HEIGHT, Palette.TRACK);
        }
        if (mark >= 0) {
            int markX = left + (int) Math.round((double) mark / max * (right - left));
            graphics.fill(markX, centerY - MARK_HEIGHT / 2, markX + 1, centerY + MARK_HEIGHT / 2, Palette.TEXT_FAINT);
        }

        int handleLeft = handleX - HANDLE_WIDTH / 2;
        int handleTop = centerY - HANDLE_HEIGHT / 2;
        if (isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard()) {
            graphics.outline(handleLeft - 1, handleTop - 1, HANDLE_WIDTH + 2, HANDLE_HEIGHT + 2, Palette.ACCENT);
        }
        int handleColor = held || isHovered() ? Palette.TEXT : mixed ? Palette.TEXT_MUTED : Palette.TEXT_SECONDARY;
        graphics.fill(handleLeft, handleTop, handleLeft + HANDLE_WIDTH, handleTop + HANDLE_HEIGHT, handleColor);
    }

    @Override
    protected void updateMessage() {
        setMessage(mixed
                ? Component.translatable(labelKey + ".mixed")
                : Component.translatable(labelKey, percentOf(value)));
    }

    @Override
    protected void applyValue() {
        int percent = percentOf(value);
        if (mixed || percent != shown) {
            mixed = false;
            shown = percent;
            write.accept(percent);
        }
    }

    @Override
    public void onClick(@NotNull MouseButtonEvent event, boolean doubleClick) {
        held = true;
        super.onClick(event, doubleClick);
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (!focused) {
            held = false;
        }
    }

    @Override
    public void onRelease(@NotNull MouseButtonEvent event) {
        super.onRelease(event);
        held = false;
    }
}
