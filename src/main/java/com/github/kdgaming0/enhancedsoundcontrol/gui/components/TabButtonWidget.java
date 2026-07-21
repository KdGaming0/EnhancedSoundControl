package com.github.kdgaming0.enhancedsoundcontrol.gui.components;

import com.daqem.uilib.gui.widget.ButtonWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Tab button drawn with vanilla's widget/tab* sprites, matching modern vanilla tab bars. */
public class TabButtonWidget extends ButtonWidget {

    private static final Identifier[] SPRITES = {
            Identifier.withDefaultNamespace("widget/tab"),
            Identifier.withDefaultNamespace("widget/tab_highlighted"),
            Identifier.withDefaultNamespace("widget/tab_selected"),
            Identifier.withDefaultNamespace("widget/tab_selected_highlighted"),
    };

    private boolean selected;

    public TabButtonWidget(int x, int y, int width, int height, Component label, OnPress onPress) {
        super(x, y, width, height, label, onPress);
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        Identifier sprite = SPRITES[(selected ? 2 : 0) + (isHovered() ? 1 : 0)];
        guiGraphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, getX(), getY(), getWidth(), getHeight());

        var font = Minecraft.getInstance().font;
        int centerX = getX() + getWidth() / 2;
        int textY = getY() + (getHeight() - font.lineHeight) / 2 + (selected ? 0 : 2);
        guiGraphics.centeredText(font, getMessage(), centerX, textY,
                selected ? 0xFFFFFFFF : 0xFFDDDDDD);

        if (selected) {
            int labelWidth = font.width(getMessage());
            guiGraphics.fill(centerX - labelWidth / 2 - 1, textY + font.lineHeight + 1,
                    centerX + labelWidth / 2 + 1, textY + font.lineHeight + 2, 0xFFFFFFFF);
        }
    }
}