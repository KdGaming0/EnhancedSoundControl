package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.daqem.uilib.gui.widget.ButtonWidget;
import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundMode;
import com.github.kdgaming0.enhancedsoundcontrol.ui.Palette;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

/**
 * One half of the header's Normal | Silent toggle: a vanilla button (same sprite, hover and focus look) that
 * makes its mode the active one. The active half shows its label in white (Silent in soft red, since it
 * mutes most of the game) with a line under it; the other half's label is grey. Each half is its own
 * button, so Tab reaches both, and each has its own tooltip.
 */
public class ModeSegment extends ButtonWidget {

    private static final int PADDING_X = 8;

    private final SoundMode mode;

    public ModeSegment(int x, int y, int width, int height, SoundMode mode) {
        super(x, y, width, height, label(mode), _ -> ModConfig.setActiveMode(mode));
        this.mode = mode;
        setTooltip(Tooltip.create(Component.translatable("enhancedsoundcontrol.menu.mode." + mode.id() + ".tooltip")));
    }

    /**
     * The width that fits either label, so both halves are the same size.
     */
    public static int segmentWidth() {
        Font font = Minecraft.getInstance().font;
        int widest = 0;
        for (SoundMode mode : SoundMode.values()) {
            widest = Math.max(widest, font.width(label(mode)));
        }
        return widest + 2 * PADDING_X;
    }

    private static Component label(SoundMode mode) {
        return Component.translatable("enhancedsoundcontrol.mode." + mode.id());
    }

    @Override
            //? if <26.4 {
    protected void extractContents(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        //?} else
        //protected void extractContents(@NotNull GuiGraphicsExtractor graphics) {
        extractDefaultSprite(graphics);
        boolean selected = ModConfig.activeMode() == mode;
        int color = !selected ? Palette.TEXT_MUTED : mode == SoundMode.SILENT ? Palette.DANGER : Palette.TEXT;
        Font font = Minecraft.getInstance().font;
        int centerX = getX() + getWidth() / 2;
        int textY = getY() + (getHeight() - font.lineHeight) / 2 + 1;
        graphics.centeredText(font, getMessage(), centerX, textY, color);
        if (selected) {
            int half = font.width(getMessage()) / 2;
            int lineY = textY + font.lineHeight;
            graphics.fill(centerX - half, lineY, centerX + half, lineY + 1, color);
        }
    }
}
