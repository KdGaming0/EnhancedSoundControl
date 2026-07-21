package com.github.kdgaming0.enhancedsoundcontrol.gui.components;

import com.daqem.uilib.api.widget.IWidget;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.function.IntConsumer;

/**
 * Vanilla-style slider bound to an integer percentage range. onChange only
 * fires for user interaction; programmatic setPercent calls stay silent.
 */
public class PercentSlider extends AbstractSliderButton implements IWidget {

    private final String label;
    private final int min;
    private final int max;
    private final boolean mutedAtMin;
    private final IntConsumer onChange;

    public PercentSlider(int x, int y, int width, int height, String label,
                         int min, int max, int initial, boolean mutedAtMin, IntConsumer onChange) {
        super(x, y, width, height, Component.empty(), 0.0);
        this.label = label;
        this.min = min;
        this.max = max;
        this.mutedAtMin = mutedAtMin;
        this.onChange = onChange;
        setPercent(initial);
    }

    public int getPercent() {
        return min + (int) Math.round(this.value * (max - min));
    }

    public void setPercent(int percent) {
        int clamped = Mth.clamp(percent, min, max);
        setValue((double) (clamped - min) / (double) (max - min));
        updateMessage();
    }

    @Override
    protected void updateMessage() {
        int percent = getPercent();
        String valueText = mutedAtMin && percent == min ? "Muted" : percent + "%";
        setMessage(Component.literal(label + ": " + valueText));
    }

    @Override
    protected void applyValue() {
        updateMessage();
        onChange.accept(getPercent());
    }
}
