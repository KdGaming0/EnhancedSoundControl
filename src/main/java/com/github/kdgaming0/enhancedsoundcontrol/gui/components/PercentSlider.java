package com.github.kdgaming0.enhancedsoundcontrol.gui.components;

import com.daqem.uilib.api.widget.IWidget;
import com.github.kdgaming0.enhancedsoundcontrol.util.Lang;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.function.IntConsumer;

/**
 * Vanilla-style slider bound to an integer percentage range. onChange only
 * fires for user interaction; programmatic setPercent calls stay silent.
 *
 * <p>That silence has to be enforced explicitly: AbstractSliderButton#setValue
 * invokes applyValue whenever the value changes, which would otherwise fire
 * onChange during construction (before the owning panel's fields are assigned
 * - a crash) and during panel re-syncs (writing stale slider values into the
 * store, which could silently delete freshly made island overrides).
 */
public class PercentSlider extends AbstractSliderButton implements IWidget {

    private final String labelKey;
    private final int min;
    private final int max;
    private final boolean mutedAtMin;
    private final IntConsumer onChange;

    private boolean syncing;

    public PercentSlider(int x, int y, int width, int height, String labelKey, int min, int max, int initial, boolean mutedAtMin, IntConsumer onChange) {
        super(x, y, width, height, Component.empty(), 0.0);
        this.labelKey = labelKey;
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
        syncing = true;
        try {
            setValue((double) (clamped - min) / (double) (max - min));
            updateMessage();
        } finally {
            syncing = false;
        }
    }

    @Override
    protected void updateMessage() {
        int percent = getPercent();
        String valueText = mutedAtMin && percent == min
                ? Lang.get("slider.muted")
                : Lang.get("slider.percent", percent);
        setMessage(Lang.text("slider.value", Lang.get(labelKey), valueText));
    }

    @Override
    protected void applyValue() {
        updateMessage();
        if (!syncing && onChange != null) {
            onChange.accept(getPercent());
        }
    }
}