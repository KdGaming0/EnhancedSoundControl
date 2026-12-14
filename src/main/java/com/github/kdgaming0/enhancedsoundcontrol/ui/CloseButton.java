package com.github.kdgaming0.enhancedsoundcontrol.ui;

import com.daqem.uilib.gui.widget.ButtonWidget;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

public class CloseButton extends ButtonWidget {

    public static final int SIZE = 16;

    private static final int CROSS_SIZE = 7;

    public CloseButton(int x, int y, Component narration, Component tooltip, Runnable close) {
        super(x, y, SIZE, SIZE, narration, _ -> close.run());
        setTooltip(Tooltip.create(tooltip));
    }

    @Override
            //? if <26.4 {
    protected void extractContents(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        //?} else
        //protected void extractContents(@NotNull GuiGraphicsExtractor graphics) {
        int color = isHoveredOrFocused() ? Palette.TEXT : Palette.TEXT_MUTED;
        int left = getX() + (SIZE - CROSS_SIZE) / 2;
        int top = getY() + (SIZE - CROSS_SIZE) / 2;
        for (int i = 0; i < CROSS_SIZE; i++) {
            graphics.fill(left + i, top + i, left + i + 1, top + i + 1, color);
            graphics.fill(left + CROSS_SIZE - 1 - i, top + i, left + CROSS_SIZE - i, top + i + 1, color);
        }
    }
}
