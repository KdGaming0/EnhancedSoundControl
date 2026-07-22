package com.github.kdgaming0.enhancedsoundcontrol.gui.components;

import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.component.EmptyComponent;
import com.daqem.uilib.gui.widget.ButtonWidget;
import com.github.kdgaming0.enhancedsoundcontrol.gui.SoundControlState;
import com.github.kdgaming0.enhancedsoundcontrol.hypixel.HypixelLocation;
import com.github.kdgaming0.enhancedsoundcontrol.hypixel.SkyBlockIslands;
import com.github.kdgaming0.enhancedsoundcontrol.sound.SoundTweaks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * "Copy to other islands" sheet, opened from the island editor: checkable
 * island rows plus Copy/Cancel. Nothing is written until Copy is pressed;
 * Copy writes the values the island editor is showing (the selected island's,
 * or Everywhere's when no island is picked) to each checked island,
 * overwriting what they had, and each island stays fully independent afterward.
 */
public class CopyIslandsComponent extends EmptyComponent {

    private final SoundControlState state;
    private final Set<String> chosen = new LinkedHashSet<>();
    private final ButtonWidget copyButton;

    public CopyIslandsComponent(int width, int height, SoundControlState state, Runnable onClose) {
        super(0, 0, width, height);
        this.state = state;

        this.copyButton = new ButtonWidget(width - 124, 0, 60, 20,
                Component.literal("Copy"), button -> {
            confirmCopy();
            onClose.run();
        });
        this.addWidget(copyButton);
        this.addWidget(new ButtonWidget(width - 60, 0, 60, 20,
                Component.literal("Cancel"), button -> onClose.run()));

        SoundListComponent list = new SoundListComponent(width,
                height - IslandEditorComponent.HEADER_HEIGHT);
        list.setY(IslandEditorComponent.HEADER_HEIGHT);
        this.addComponent(list);

        String here = HypixelLocation.currentMode();
        List<CopyRow> rows = new ArrayList<>();
        for (String mode : IslandEditorComponent.orderedModes(here)) {
            if (mode.equals(state.getEditorIsland())) continue;
            rows.add(new CopyRow(list.rowWidth(), mode, mode.equals(here)));
        }
        list.setRows(rows);
    }

    private void confirmCopy() {
        Identifier sound = state.getSelectedId();
        if (sound == null || chosen.isEmpty()) return;
        SoundTweaks.Tweak values = SoundTweaks.resolveForTarget(sound, state.getEditorIsland());
        for (String mode : chosen) {
            SoundTweaks.setScoped(sound, mode, values);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY,
                                   float partialTick, int parentWidth, int parentHeight) {
        copyButton.active = !chosen.isEmpty();
        Font font = Minecraft.getInstance().font;
        String title = font.plainSubstrByWidth(
                "Copy the " + state.editorIslandLabel() + " values to:", getWidth() - 134);
        guiGraphics.text(font, title, getTotalX(), getTotalY() + 6,
                IslandEditorComponent.COLOR_TITLE, true);
    }

    /**
     * One checkable destination island.
     */
    private final class CopyRow extends AbstractComponent {

        private static final int ROW_HEIGHT = SoundEntryRow.ROW_HEIGHT;
        private static final int COLOR_HOVER = 0x1AFFFFFF;
        private static final int COLOR_NAME = 0xFFFFFFFF;
        private static final int COLOR_HERE = 0xFF55FF55;
        private static final int COLOR_VALUES = 0xFFAAAAAA;
        private static final int COLOR_BOX = 0xFF888888;
        private static final int COLOR_MARK = 0xFFFFB020;

        private final String mode;
        private final boolean here;
        private final RowHitBox hitBox;

        CopyRow(int width, String mode, boolean here) {
            super(0, 0, width, ROW_HEIGHT);
            this.mode = mode;
            this.here = here;
            this.hitBox = new RowHitBox(0, 0, width, ROW_HEIGHT, button -> {
                if (!chosen.remove(mode)) chosen.add(mode);
            });
            this.addWidget(hitBox);
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY,
                                       float partialTick, int parentWidth, int parentHeight) {
            Font font = Minecraft.getInstance().font;
            int x = getTotalX();
            int y = getTotalY();
            int width = getWidth();
            int textY = y + (ROW_HEIGHT - font.lineHeight) / 2;

            if (hitBox.isHovered()) {
                guiGraphics.fill(x, y, x + width, y + ROW_HEIGHT, COLOR_HOVER);
            }

            int boxX = x + 5;
            int boxY = y + (ROW_HEIGHT - 8) / 2;
            guiGraphics.outline(boxX, boxY, 8, 8, COLOR_BOX);
            if (chosen.contains(mode)) {
                guiGraphics.fill(boxX + 2, boxY + 2, boxX + 6, boxY + 6, COLOR_MARK);
            }

            String name = SkyBlockIslands.displayName(mode);
            guiGraphics.text(font, name, boxX + 13, textY, COLOR_NAME, false);
            if (here) {
                guiGraphics.text(font, " (here)", boxX + 13 + font.width(name), textY, COLOR_HERE, false);
            }

            // Shows what would be overwritten.
            Identifier sound = state.getSelectedId();
            if (sound != null) {
                String summary = SoundTweaks.getScoped(sound, mode).summarize();
                if (!summary.isEmpty()) {
                    guiGraphics.text(font, summary, x + width - 5 - font.width(summary), textY,
                            COLOR_VALUES, false);
                }
            }
        }
    }
}
