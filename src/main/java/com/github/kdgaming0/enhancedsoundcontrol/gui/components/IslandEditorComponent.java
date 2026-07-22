package com.github.kdgaming0.enhancedsoundcontrol.gui.components;

import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.component.EmptyComponent;
import com.daqem.uilib.gui.widget.ButtonWidget;
import com.github.kdgaming0.enhancedsoundcontrol.gui.SoundControlState;
import com.github.kdgaming0.enhancedsoundcontrol.gui.SoundNames;
import com.github.kdgaming0.enhancedsoundcontrol.gui.UiColors;
import com.github.kdgaming0.enhancedsoundcontrol.hypixel.HypixelLocation;
import com.github.kdgaming0.enhancedsoundcontrol.hypixel.SkyBlockIslands;
import com.github.kdgaming0.enhancedsoundcontrol.sound.SoundTweaks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Per-island editor for the selected sound, opened by the edit panel's
 * "Edit per island" button. Replaces the sound list: islands on the left,
 * the clicked island's sliders on the right. Selecting an island never
 * writes a value; only dragging a slider creates or updates that island's
 * override, and the selection is dropped when the editor closes.
 */
public class IslandEditorComponent extends EmptyComponent {

    static final int HEADER_HEIGHT = 26;

    private static final int REMOVE_ALL_CLICKS = 3;
    private static final long REMOVE_ALL_WINDOW_MILLIS = 5_000;

    private static final Component COPY_TOOLTIP_ACTIVE = Component.literal(
            "Copy the values you set for this island onto other islands. You pick the islands "
                    + "and confirm before anything is written.");
    private static final Component COPY_TOOLTIP_SELECT_FIRST = Component.literal(
            "Click an island and edit it first, then you can copy its values on to other islands.");

    private final SoundControlState state;
    private final int rightX;
    private final int rightWidth;
    private final TweakSliderGroup sliders;
    private final ButtonWidget removeButton;
    private final ButtonWidget copyButton;
    private final ButtonWidget removeAllButton;
    private boolean copyTooltipActive = false;    private final ConfirmClicks removeAllConfirm =
            new ConfirmClicks(REMOVE_ALL_CLICKS, REMOVE_ALL_WINDOW_MILLIS, this::updateRemoveAllLabel);
    private boolean widgetsVisible = true;
    private @Nullable String cachedTitle;
    public IslandEditorComponent(int width, int height, SoundControlState state,
                                 Runnable onDone, Runnable onCopyOpen) {
        super(0, 0, width, height);
        this.state = state;

        this.addWidget(new ButtonWidget(width - 60, 0, 60, 20,
                Component.literal("Done"), button -> onDone.run()));
        this.copyButton = new ButtonWidget(width - 134, 0, 70, 20,
                Component.literal("Copy to..."), button -> onCopyOpen.run());
        this.copyButton.setTooltip(Tooltip.create(COPY_TOOLTIP_SELECT_FIRST));
        this.addWidget(this.copyButton);

        this.removeAllButton = new ButtonWidget(width - 258, 0, 120, 20,
                Component.empty(), button -> onRemoveAll());
        updateRemoveAllLabel();
        this.addWidget(this.removeAllButton);

        int leftWidth = (int) (width * 0.45F);
        this.rightX = leftWidth + 8;
        this.rightWidth = width - rightX;

        SoundListComponent list = new SoundListComponent(leftWidth, height - HEADER_HEIGHT);
        list.setY(HEADER_HEIGHT);
        this.addComponent(list);

        String here = HypixelLocation.currentMode();
        List<IslandRow> rows = new ArrayList<>();
        for (String mode : orderedModes(here)) {
            rows.add(new IslandRow(list.rowWidth(), state, mode, mode.equals(here)));
        }
        list.setRows(rows);

        int slidersY = HEADER_HEIGHT + 30;
        this.sliders = new TweakSliderGroup(state::getSelectedId, state::getEditorIsland, true,
                rightX, slidersY, rightWidth,
                rightX, slidersY + 24, rightWidth,
                rightX, slidersY + 48, 60);
        this.removeButton = new ButtonWidget(rightX + 64, slidersY + 48, rightWidth - 64, 20,
                Component.literal("Remove override"), button -> {
            Identifier selected = state.getSelectedId();
            String island = state.getEditorIsland();
            if (selected != null && island != null) SoundTweaks.resetScoped(selected, island);
        });

        this.addWidget(sliders.volumeSlider);
        this.addWidget(sliders.frequencySlider);
        this.addWidget(sliders.testButton);
        this.addWidget(removeButton);

        removeButton.setTooltip(Tooltip.create(Component.literal(
                "Remove this island's override so the sound uses the Everywhere values here again.")));
    }

    /**
     * All islands for a sheet, with the island the player is standing on pinned first.
     */
    static List<String> orderedModes(@Nullable String here) {
        List<String> modes = SkyBlockIslands.allModes(SoundTweaks.allReferencedIslandModes());
        if (here != null && modes.remove(here)) {
            modes.addFirst(here);
        }
        return modes;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick, int parentWidth, int parentHeight) {
        Identifier sound = state.getSelectedId();
        if (sound == null) return;
        Font font = Minecraft.getInstance().font;
        int x = getTotalX();
        int y = getTotalY();

        tickRemoveAll(sound);

        // The selection can't change while this sheet is open, so the title is stable.
        if (cachedTitle == null) {
            cachedTitle = font.plainSubstrByWidth("Edit Sound \"" + SoundNames.displayName(sound)
                    + "\" per island:", getWidth() - 268);
        }
        guiGraphics.text(font, cachedTitle, x, y + 6, UiColors.TITLE, true);

        String island = state.getEditorIsland();
        if (island == null) {
            renderNoSelection(guiGraphics, font, x, y);
            return;
        }

        setWidgetsVisible(true);
        sliders.sync();
        renderIslandPane(guiGraphics, font, sound, island, x, y);
    }

    private void tickRemoveAll(Identifier sound) {
        boolean anyOverrides = SoundTweaks.islandOverrideCount(sound) > 0;
        removeAllButton.active = anyOverrides;
        if (!anyOverrides) {
            removeAllConfirm.disarm();
        }
        removeAllConfirm.tickTimeout();
    }

    private void renderNoSelection(GuiGraphicsExtractor guiGraphics, Font font, int x, int y) {
        copyButton.active = false;
        if (copyTooltipActive) {
            copyTooltipActive = false;
            copyButton.setTooltip(Tooltip.create(COPY_TOOLTIP_SELECT_FIRST));
        }
        setWidgetsVisible(false);
        guiGraphics.centeredText(font,
                Component.literal("Select an island on the left."),
                x + rightX + rightWidth / 2,
                y + HEADER_HEIGHT + (getHeight() - HEADER_HEIGHT) / 2 - 4, UiColors.MUTED);
    }

    private void renderIslandPane(GuiGraphicsExtractor guiGraphics, Font font,
                                  Identifier sound, String island, int x, int y) {
        String name = font.plainSubstrByWidth(SkyBlockIslands.displayName(island), rightWidth);
        guiGraphics.text(font, name, x + rightX, y + HEADER_HEIGHT + 4, UiColors.TITLE, true);
        boolean overridden = SoundTweaks.hasIslandOverride(sound, island);
        guiGraphics.text(font, overridden ? "Override set" : "Using Everywhere values", x + rightX,
                y + HEADER_HEIGHT + 16, overridden ? UiColors.ACCENT : UiColors.SUBTITLE, true);
        copyButton.active = overridden;
        removeButton.active = overridden;
        if (copyTooltipActive != overridden) {
            copyTooltipActive = overridden;
            copyButton.setTooltip(Tooltip.create(overridden ? COPY_TOOLTIP_ACTIVE : COPY_TOOLTIP_SELECT_FIRST));
        }
    }

    private void onRemoveAll() {
        Identifier sound = state.getSelectedId();
        if (sound == null) return;
        if (removeAllConfirm.click()) {
            SoundTweaks.resetAllIslands(sound);
        }
    }

    private void updateRemoveAllLabel() {
        boolean armed = removeAllConfirm.isArmed();
        int clicksLeft = removeAllConfirm.clicksLeft();
        removeAllButton.setMessage(Component.literal(armed
                ? "Sure? (" + clicksLeft + ")"
                : "Remove all overrides"));
        removeAllButton.setTooltip(Tooltip.create(Component.literal(armed
                ? "Click " + clicksLeft + " more time" + (clicksLeft == 1 ? "" : "s")
                  + " to remove this sound's overrides on every island. This cannot be undone."
                : "Remove this sound's overrides on every island, so it uses the Everywhere "
                  + "values everywhere again. Requires " + REMOVE_ALL_CLICKS
                  + " clicks and cannot be undone.")));
    }

    private void setWidgetsVisible(boolean visible) {
        if (this.widgetsVisible == visible) return;
        this.widgetsVisible = visible;
        sliders.setVisible(visible);
        removeButton.visible = visible;
    }

    /**
     * One selectable island row; shows the island's stored override values, if any.
     */
    private static final class IslandRow extends AbstractComponent {

        private static final int ROW_HEIGHT = SoundEntryRow.ROW_HEIGHT;
        private static final int COLOR_SELECTED = 0x33FFFFFF;

        private final SoundControlState state;
        private final String mode;
        private final boolean here;
        private final RowHitBox hitBox;

        IslandRow(int width, SoundControlState state, String mode, boolean here) {
            super(0, 0, width, ROW_HEIGHT);
            this.state = state;
            this.mode = mode;
            this.here = here;
            this.hitBox = new RowHitBox(0, 0, width, ROW_HEIGHT,
                    button -> state.setEditorIsland(mode));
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

            if (mode.equals(state.getEditorIsland())) {
                guiGraphics.fill(x, y, x + width, y + ROW_HEIGHT, COLOR_SELECTED);
            } else if (hitBox.isHovered()) {
                guiGraphics.fill(x, y, x + width, y + ROW_HEIGHT, UiColors.HOVER);
            }

            IslandRows.drawName(guiGraphics, font, x + 5, textY, mode, here);
            IslandRows.drawSummary(guiGraphics, font, state.getSelectedId(), mode, x, width, textY);
        }
    }


}
