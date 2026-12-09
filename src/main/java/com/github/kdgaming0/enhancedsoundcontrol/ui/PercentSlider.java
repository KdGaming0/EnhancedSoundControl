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

/**
 * A slider over whole percents, 0 to {@code max}, labelled e.g. "Volume: 50%".
 *
 * <p>It doesn't own its value: each frame it shows what {@code read} returns, except while the player
 * is dragging it, and each step of a drag (or arrow key) is passed to {@code write}. So a reset or a
 * newly selected sound shows up without the caller having to push values into it.
 */
public class PercentSlider extends AbstractSliderButton implements IWidget {

    private final String labelKey;
    private final int max;
    private final IntSupplier read;
    private final IntConsumer write;

    /**
     * The percent on display; MIN_VALUE until the first frame reads the real value.
     */
    private int shown = Integer.MIN_VALUE;
    private boolean held;

    /**
     * @param labelKey translation key with one {@code %s} for the number, e.g. {@code "Volume: %s%%"}
     * @param read     called only while the slider is visible
     */
    public PercentSlider(int x, int y, int width, int height, String labelKey, int max,
                         IntSupplier read, IntConsumer write) {
        super(x, y, width, height, Component.empty(), 0);
        this.labelKey = labelKey;
        this.max = max;
        this.read = read;
        this.write = write;
    }

    private void show(int percent) {
        shown = percent;
        value = (double) percent / max;
        updateMessage();
    }

    private int percentOf(double sliderValue) {
        return (int) Math.round(sliderValue * max);
    }

    @Override
    public void extractWidgetRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (held && !Minecraft.getInstance().mouseHandler.isLeftPressed()) {
            held = false;
        }
        if (!held) {
            int stored = read.getAsInt();
            if (stored != shown) {
                show(stored);
            }
        }
        super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    protected void updateMessage() {
        setMessage(Component.translatable(labelKey, percentOf(value)));
    }

    @Override
    protected void applyValue() {
        int percent = percentOf(value);
        if (percent != shown) {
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
