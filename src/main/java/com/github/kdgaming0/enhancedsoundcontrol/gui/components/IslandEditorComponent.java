package com.github.kdgaming0.enhancedsoundcontrol.gui.components;

import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.component.EmptyComponent;
import com.daqem.uilib.gui.widget.ButtonWidget;
import com.github.kdgaming0.enhancedsoundcontrol.gui.SoundControlState;
import com.github.kdgaming0.enhancedsoundcontrol.gui.SoundNames;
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
    static final int COLOR_TITLE = 0xFFFFFFFF;

    private static final int COLOR_SUBTITLE = 0xFF999999;
    private static final int COLOR_MODIFIED = 0xFFFFB020;
    private static final int COLOR_PLACEHOLDER = 0xFFAAAAAA;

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
    private final PercentSlider volumeSlider;
    private final PercentSlider frequencySlider;
    private final ButtonWidget testButton;
    private final ButtonWidget removeButton;
    private final ButtonWidget copyButton;
    private final ButtonWidget removeAllButton;

    private boolean copyTooltipActive = false;
    private int removeAllClicksLeft = REMOVE_ALL_CLICKS;
    private long lastRemoveAllClickMillis;

    private int lastSeenRevision = -1;
    private @Nullable String lastSyncedIsland;
    private boolean widgetsVisible = true;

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
        this.volumeSlider = new PercentSlider(rightX, slidersY, rightWidth, 20, "Volume",
                0, SoundTweaks.MAX_VOLUME, SoundTweaks.DEFAULT_VOLUME, false,
                percent -> applySlidersToStore());
        this.frequencySlider = new PercentSlider(rightX, slidersY + 24, rightWidth, 20, "Frequency",
                0, SoundTweaks.MAX_FREQUENCY, SoundTweaks.DEFAULT_FREQUENCY, true,
                percent -> applySlidersToStore());
        this.testButton = new SilentButton(rightX, slidersY + 48, 60, 20,
                Component.literal("Test"), button -> {
            Identifier selected = state.getSelectedId();
            if (selected != null) SoundTweaks.preview(selected, volumeSlider.getPercent());
        });
        this.removeButton = new ButtonWidget(rightX + 64, slidersY + 48, rightWidth - 64, 20,
                Component.literal("Remove override"), button -> {
            Identifier selected = state.getSelectedId();
            String island = state.getEditorIsland();
            if (selected != null && island != null) SoundTweaks.resetScoped(selected, island);
        });

        this.addWidget(volumeSlider);
        this.addWidget(frequencySlider);
        this.addWidget(testButton);
        this.addWidget(removeButton);

        volumeSlider.setTooltip(Tooltip.create(Component.literal(
                "How loud this sound plays on this island. 100% is vanilla, up to 200% amplifies it, 0% mutes it.")));
        frequencySlider.setTooltip(Tooltip.create(Component.literal(
                "Chance for the sound to play on this island. 100% plays every time, 50% skips about half, 0% never plays.")));
        testButton.setTooltip(Tooltip.create(Component.literal(
                "Play this sound once at the volume shown above (ignores frequency).")));
        removeButton.setTooltip(Tooltip.create(Component.literal(
                "Remove this island's override so the sound uses the Everywhere values here again.")));
    }

    /**
     * All islands for a sheet, with the island the player is standing on pinned first.
     */
    static List<String> orderedModes(@Nullable String here) {
        List<String> modes = SkyBlockIslands.allModes(SoundTweaks.allReferencedIslandModes());
        if (here != null && modes.remove(here)) {
            modes.add(0, here);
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

        boolean anyOverrides = !SoundTweaks.islandModes(sound).isEmpty();
        removeAllButton.active = anyOverrides;
        boolean removeAllArmed = removeAllClicksLeft < REMOVE_ALL_CLICKS;
        if (removeAllArmed && (!anyOverrides
                || System.currentTimeMillis() - lastRemoveAllClickMillis > REMOVE_ALL_WINDOW_MILLIS)) {
            removeAllClicksLeft = REMOVE_ALL_CLICKS;
            updateRemoveAllLabel();
        }

        String title = font.plainSubstrByWidth("Edit Sound \"" + SoundNames.displayName(sound)
                + "\" per island:", getWidth() - 268);
        guiGraphics.text(font, title, x, y + 6, COLOR_TITLE, true);

        String island = state.getEditorIsland();
        if (island == null) {
            copyButton.active = false;
            if (copyTooltipActive) {
                copyTooltipActive = false;
                copyButton.setTooltip(Tooltip.create(COPY_TOOLTIP_SELECT_FIRST));
            }
            setWidgetsVisible(false);
            guiGraphics.centeredText(font,
                    Component.literal("Select an island on the left."),
                    x + rightX + rightWidth / 2,
                    y + HEADER_HEIGHT + (getHeight() - HEADER_HEIGHT) / 2 - 4, COLOR_PLACEHOLDER);
            return;
        }

        setWidgetsVisible(true);
        if (lastSeenRevision != SoundTweaks.revision() || !island.equals(lastSyncedIsland)) {
            SoundTweaks.Tweak tweak = SoundTweaks.resolveForTarget(sound, island);
            volumeSlider.setPercent(tweak.volume());
            frequencySlider.setPercent(tweak.frequency());
            lastSeenRevision = SoundTweaks.revision();
            lastSyncedIsland = island;
        }

        String name = font.plainSubstrByWidth(SkyBlockIslands.displayName(island), rightWidth);
        guiGraphics.text(font, name, x + rightX, y + HEADER_HEIGHT + 4, COLOR_TITLE, true);
        boolean overridden = SoundTweaks.hasIslandOverride(sound, island);
        guiGraphics.text(font, overridden ? "Override set" : "Using Everywhere values", x + rightX,
                y + HEADER_HEIGHT + 16, overridden ? COLOR_MODIFIED : COLOR_SUBTITLE, true);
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
        long now = System.currentTimeMillis();
        if (now - lastRemoveAllClickMillis > REMOVE_ALL_WINDOW_MILLIS) {
            removeAllClicksLeft = REMOVE_ALL_CLICKS;
        }
        lastRemoveAllClickMillis = now;
        removeAllClicksLeft--;
        if (removeAllClicksLeft <= 0) {
            SoundTweaks.resetAllIslands(sound);
            removeAllClicksLeft = REMOVE_ALL_CLICKS;
        }
        updateRemoveAllLabel();
    }

    private void updateRemoveAllLabel() {
        boolean armed = removeAllClicksLeft < REMOVE_ALL_CLICKS;
        removeAllButton.setMessage(Component.literal(armed
                ? "Sure? (" + removeAllClicksLeft + ")"
                : "Remove all overrides"));
        removeAllButton.setTooltip(Tooltip.create(Component.literal(armed
                ? "Click " + removeAllClicksLeft + " more time" + (removeAllClicksLeft == 1 ? "" : "s")
                  + " to remove this sound's overrides on every island. This cannot be undone."
                : "Remove this sound's overrides on every island, so it uses the Everywhere "
                  + "values everywhere again. Requires " + REMOVE_ALL_CLICKS
                  + " clicks and cannot be undone.")));
    }

    private void applySlidersToStore() {
        Identifier sound = state.getSelectedId();
        String island = state.getEditorIsland();
        if (sound == null || island == null) return;
        SoundTweaks.setScoped(sound, island,
                new SoundTweaks.Tweak(volumeSlider.getPercent(), frequencySlider.getPercent()));
    }

    private void setWidgetsVisible(boolean visible) {
        if (this.widgetsVisible == visible) return;
        this.widgetsVisible = visible;
        volumeSlider.visible = visible;
        frequencySlider.visible = visible;
        testButton.visible = visible;
        removeButton.visible = visible;
    }

    /**
     * One selectable island row; shows the island's stored override values, if any.
     */
    private static final class IslandRow extends AbstractComponent {

        private static final int ROW_HEIGHT = SoundEntryRow.ROW_HEIGHT;
        private static final int COLOR_HOVER = 0x1AFFFFFF;
        private static final int COLOR_SELECTED = 0x33FFFFFF;
        private static final int COLOR_NAME = 0xFFFFFFFF;
        private static final int COLOR_HERE = 0xFF55FF55;
        private static final int COLOR_VALUES = 0xFFAAAAAA;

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
                guiGraphics.fill(x, y, x + width, y + ROW_HEIGHT, COLOR_HOVER);
            }

            String name = SkyBlockIslands.displayName(mode);
            guiGraphics.text(font, name, x + 5, textY, COLOR_NAME, false);
            if (here) {
                guiGraphics.text(font, " (here)", x + 5 + font.width(name), textY, COLOR_HERE, false);
            }

            // Each row shows its stored override so every customization of the
            // sound is visible at a glance.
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