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

/**
 * The 16×16 reset button beside a slider: a vanilla button with a reset icon on it. It enables itself
 * when {@code canReset} says there is something to reset, and its tooltip ("Reset to 100%") follows
 * {@code tooltip}.
 */
public class ResetButton extends ButtonWidget {

    public static final int SIZE = 16;

    private static final Identifier ICON = Identifier.fromNamespaceAndPath(EnhancedSoundControl.MOD_ID, "icon/reset");
    private static final int ICON_COLOR = 0xFFFFFFFF;
    /**
     * Vanilla's colour for the label of a disabled button.
     */
    private static final int ICON_COLOR_INACTIVE = 0xFFA0A0A0;
    private static final float SHADOW_BRIGHTNESS = 0.25F;

    private final BooleanSupplier canReset;
    private final Supplier<Component> tooltip;
    private Component shownTooltip;

    public ResetButton(int x, int y, Component narration, BooleanSupplier canReset, Supplier<Component> tooltip,
                       Runnable reset) {
        super(x, y, SIZE, SIZE, narration, button -> reset.run());
        this.canReset = canReset;
        this.tooltip = tooltip;
    }

    @Override
    protected void extractContents(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        active = canReset.getAsBoolean();
        Component text = tooltip.get();
        if (!Objects.equals(text, shownTooltip)) {
            shownTooltip = text;
            setTooltip(Tooltip.create(text));
        }

        extractDefaultSprite(graphics);
        int color = active ? ICON_COLOR : ICON_COLOR_INACTIVE;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ICON, getX() + 1, getY() + 1, SIZE, SIZE,
                ARGB.scaleRGB(color, SHADOW_BRIGHTNESS));
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ICON, getX(), getY(), SIZE, SIZE, color);
    }
}
