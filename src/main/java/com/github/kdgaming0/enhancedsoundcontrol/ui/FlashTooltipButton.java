package com.github.kdgaming0.enhancedsoundcontrol.ui;

import com.daqem.uilib.gui.widget.ButtonWidget;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A vanilla button that confirms a press with a short tooltip instead of changing its label, so it can
 * be pressed again straight away. {@link #flash} shows the feedback tooltip; after {@link #FLASH_MS} the
 * button's normal tooltip (or none) comes back. Each flash restarts the timer.
 */
public class FlashTooltipButton extends ButtonWidget {

    public static final long FLASH_MS = 1500;

    private final @Nullable Tooltip normalTooltip;
    private long flashedAt = Long.MIN_VALUE;
    private boolean flashing;

    public FlashTooltipButton(int x, int y, int width, int height, Component message,
                              @Nullable Component normalTooltip, OnPress onPress) {
        super(x, y, width, height, message, onPress);
        this.normalTooltip = normalTooltip == null ? null : Tooltip.create(normalTooltip);
        setTooltip(this.normalTooltip);
    }

    /**
     * Shows {@code feedback} as the tooltip for {@link #FLASH_MS}.
     */
    public void flash(Component feedback) {
        setTooltip(Tooltip.create(feedback));
        flashedAt = Util.getMillis();
        flashing = true;
    }

    @Override
            //? if <26.4 {
    protected void extractContents(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        //?} else
        //protected void extractContents(@NotNull GuiGraphicsExtractor graphics) {
        if (flashing && Util.getMillis() - flashedAt >= FLASH_MS) {
            flashing = false;
            setTooltip(normalTooltip);
        }
        //? if <26.4 {
        super.extractContents(graphics, mouseX, mouseY, partialTick);
        //?} else
        //super.extractContents(graphics);
    }
}
