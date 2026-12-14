package com.github.kdgaming0.enhancedsoundcontrol.ui;

import com.daqem.uilib.gui.widget.EditBoxWidget;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

/**
 * A text box framed like a closed {@link Dropdown} (grey border, translucent fill) in place of vanilla's
 * black field with a white border.
 *
 * <p>The box stays bordered, so vanilla still insets and centres the text. Only {@link #isBordered()}
 * says otherwise: vanilla asks it in exactly two places, whether to draw its border sprite (skipped, the
 * frame is drawn here instead) and the text's room ({@link #getInnerWidth()}, kept at the bordered value).
 */
public class SearchField extends EditBoxWidget {

    private static final int BORDERED_INSET = 4;

    public SearchField(Font font, int x, int y, int width, int height, Component message) {
        super(font, x, y, width, height, message);
    }

    @Override
    public boolean isBordered() {
        return false;
    }

    @Override
    public int getInnerWidth() {
        return getWidth() - 2 * BORDERED_INSET;
    }

    @Override
            //? if <26.4 {
    public void extractWidgetRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                         float partialTick) {
        //?} else
        //public void extractWidgetRenderState(@NotNull GuiGraphicsExtractor graphics) {
        if (!isVisible()) {
            return;
        }
        Dropdown.frame(graphics, getX(), getY(), getWidth(), getHeight(), isHoveredOrFocused());
        //? if <26.4 {
        super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTick);
        //?} else
        //super.extractWidgetRenderState(graphics);
    }
}
