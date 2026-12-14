package com.github.kdgaming0.enhancedsoundcontrol.ui;

import com.daqem.uilib.gui.widget.ButtonWidget;
import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public class ResetButton extends ButtonWidget {

    public static final int SIZE = 16;

    private static final Identifier ICON = Identifier.fromNamespaceAndPath(EnhancedSoundControl.MOD_ID, "icon/reset");
    private static final float SHADOW_BRIGHTNESS = 0.25F;

    private final BooleanSupplier canReset;
    private final Supplier<Component> tooltip;
    private Component shownTooltip;

    public ResetButton(int x, int y, Component narration, BooleanSupplier canReset, Supplier<Component> tooltip,
                       Runnable reset) {
        super(x, y, SIZE, SIZE, narration, _ -> reset.run());
        this.canReset = canReset;
        this.tooltip = tooltip;
    }

    @Override
            //? if <26.4 {
    protected void extractContents(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        //?} else
        //protected void extractContents(@NotNull GuiGraphicsExtractor graphics) {
        active = canReset.getAsBoolean();
        Component text = tooltip.get();
        if (!Objects.equals(text, shownTooltip)) {
            shownTooltip = text;
            setTooltip(Tooltip.create(text));
        }

        int color = !active ? Palette.TEXT_FAINT : isHoveredOrFocused() ? Palette.TEXT : Palette.TEXT_MUTED;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ICON, getX() + 1, getY() + 1, SIZE, SIZE,
                ARGB.scaleRGB(color, SHADOW_BRIGHTNESS));
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ICON, getX(), getY(), SIZE, SIZE, color);
    }
}
