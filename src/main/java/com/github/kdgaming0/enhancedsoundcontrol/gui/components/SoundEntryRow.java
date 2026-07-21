package com.github.kdgaming0.enhancedsoundcontrol.gui.components;

import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.widget.ButtonWidget;
import com.github.kdgaming0.enhancedsoundcontrol.gui.SoundControlState;
import com.github.kdgaming0.enhancedsoundcontrol.gui.SoundNames;
import com.github.kdgaming0.enhancedsoundcontrol.sound.SoundTweaks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.function.Supplier;

/**
 * One row in a sound list: name, gray id, right-aligned meta text and an amber
 * dot when edited. Selection uses vanilla's list style (white frame, black fill).
 */
public class SoundEntryRow extends AbstractComponent {

    public static final int ROW_HEIGHT = 22;

    private static final int COLOR_HOVER = 0x1AFFFFFF;
    private static final int COLOR_NAME = 0xFFFFFFFF;
    private static final int COLOR_ID = 0xFF888888;
    private static final int COLOR_META = 0xFFAAAAAA;
    private static final int COLOR_EDITED_DOT = 0xFFFFB020;

    private final Identifier id;
    private final SoundControlState state;
    private final Supplier<String> metaSupplier;
    private final int rightInset;
    private final RowHitBox hitBox;
    private final String displayName;

    public SoundEntryRow(int width, Identifier id, SoundControlState state,
                         Supplier<String> metaSupplier, boolean showResetButton) {
        super(0, 0, width, ROW_HEIGHT);
        this.id = id;
        this.state = state;
        this.metaSupplier = metaSupplier;
        this.rightInset = showResetButton ? 50 : 0;
        this.displayName = SoundNames.displayName(id);

        this.hitBox = new RowHitBox(0, 0, width - this.rightInset, ROW_HEIGHT,
                button -> state.select(id));
        this.hitBox.setTooltip(Tooltip.create(Component.literal(id.toString())));
        this.addWidget(hitBox);

        if (showResetButton) {
            this.addWidget(new ButtonWidget(width - 46, 2, 44, 18,
                    Component.literal("Reset"), button -> SoundTweaks.reset(id)));
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY,
                                   float partialTick, int parentWidth, int parentHeight) {
        Font font = Minecraft.getInstance().font;
        int x = getTotalX();
        int y = getTotalY();
        int width = getWidth();
        int textY = y + (ROW_HEIGHT - font.lineHeight) / 2;

        if (id.equals(state.getSelectedId())) {
            guiGraphics.fill(x, y, x + width, y + ROW_HEIGHT, 0xFFFFFFFF);
            guiGraphics.fill(x + 1, y + 1, x + width - 1, y + ROW_HEIGHT - 1, 0xFF000000);
        } else if (hitBox.isHovered()) {
            guiGraphics.fill(x, y, x + width, y + ROW_HEIGHT, COLOR_HOVER);
        }

        String meta = metaSupplier.get();
        int metaWidth = font.width(meta);
        boolean edited = SoundTweaks.isEdited(id);
        int dotWidth = edited ? 10 : 0;
        int metaRight = x + width - 5 - rightInset;

        guiGraphics.text(font, meta, metaRight - metaWidth, textY, COLOR_META, false);
        if (edited) {
            int dotX = metaRight - metaWidth - dotWidth + 2;
            guiGraphics.fill(dotX, textY + 2, dotX + 4, textY + 6, COLOR_EDITED_DOT);
        }

        // Name + gray id, truncated to whatever space remains.
        int available = (metaRight - metaWidth - dotWidth - 6) - (x + 5);
        if (available > 0) {
            String name = font.plainSubstrByWidth(displayName, available);
            guiGraphics.text(font, name, x + 5, textY, COLOR_NAME, false);
            int nameWidth = font.width(name);
            String idText = font.plainSubstrByWidth(" · " + SoundNames.idForDisplay(id),
                    Math.max(0, available - nameWidth));
            guiGraphics.text(font, idText, x + 5 + nameWidth, textY, COLOR_ID, false);
        }
    }

    /** Invisible button that provides hover/click/focus/tooltip for the whole row. */
    private static class RowHitBox extends ButtonWidget {

        RowHitBox(int x, int y, int width, int height, OnPress onPress) {
            super(x, y, width, height, Component.empty(), onPress);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
            // Intentionally blank: the row draws itself.
        }
    }
}
