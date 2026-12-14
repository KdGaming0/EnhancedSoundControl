package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.daqem.uilib.gui.widget.ButtonWidget;
import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.ui.Palette;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

import java.util.function.BooleanSupplier;

/**
 * The flat "Reset all" button at the end of the view tab row: a reset icon and grey text, soft red under
 * the mouse or keyboard focus since it's destructive. It always takes the same spot and is greyed out
 * while {@code canReset} says there is nothing to reset.
 */
public class ResetAllButton extends ButtonWidget {

    private static final Identifier ICON = Identifier.fromNamespaceAndPath(EnhancedSoundControl.MOD_ID, "icon/reset");
    private static final int ICON_SIZE = 16;
    private static final int ICON_GAP = 1;

    private final BooleanSupplier canReset;

    public ResetAllButton(int right, int y, int height, Component message, BooleanSupplier canReset,
                          Runnable press) {
        super(right - widthFor(message), y, widthFor(message), height, message, _ -> press.run());
        this.canReset = canReset;
    }

    private static int widthFor(Component message) {
        return ICON_SIZE + ICON_GAP + Minecraft.getInstance().font.width(message);
    }

    @Override
            //? if <26.4 {
    protected void extractContents(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        //?} else
        //protected void extractContents(@NotNull GuiGraphicsExtractor graphics) {
        active = canReset.getAsBoolean();
        int color = !active ? Palette.TEXT_FAINT : isHoveredOrFocused() ? Palette.DANGER : Palette.TEXT_MUTED;
        Font font = Minecraft.getInstance().font;
        int iconY = getY() + (getHeight() - ICON_SIZE) / 2;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ICON, getX(), iconY, ICON_SIZE, ICON_SIZE, color);
        graphics.text(font, getMessage(), getX() + ICON_SIZE + ICON_GAP,
                getY() + (getHeight() - font.lineHeight) / 2 + 1, color, true);
    }
}
