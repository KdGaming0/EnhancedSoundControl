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
import com.github.kdgaming0.enhancedsoundcontrol.util.Lang;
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
 * writes a value; only dragging a slider or pressing the action button
 * creates or updates that island's override, and the selection is dropped
 * when the editor closes.
 *
 * <p>In silent mode the pane is phrased around what the island actually does
 * ("Allowed"/"Muted") rather than around overrides, and the action button
 * offers the useful opposite: Allow here / Mute here while the island is
 * following Everywhere, Remove override once it has its own value. Dragging
 * the volume slider to 0 is easy (it is the slider's end) but to exactly 100
 * is not, which is why allowing needs a button and muting could live without
 * one. Normal mode keeps the plain "Remove override" button it always had.
 */
public class IslandEditorComponent extends EmptyComponent {

    static final int HEADER_HEIGHT = 26;

    private static final int REMOVE_ALL_CLICKS = 3;
    private static final long REMOVE_ALL_WINDOW_MILLIS = 5_000;

    private static final Component COPY_TOOLTIP_ACTIVE = Lang.text("copy.open.tooltip");
    private static final Component COPY_TOOLTIP_SELECT_FIRST = Lang.text("copy.open.tooltip.select_first");

    private final SoundControlState state;
    private final int rightX;
    private final int rightWidth;
    private final TweakSliderGroup sliders;
    private final ButtonWidget removeButton;
    private final ButtonWidget copyButton;
    private final ButtonWidget removeAllButton;
    private boolean copyTooltipActive = false;
    private boolean widgetsVisible = true;    private final ConfirmClicks removeAllConfirm =
            new ConfirmClicks(REMOVE_ALL_CLICKS, REMOVE_ALL_WINDOW_MILLIS, this::updateRemoveAllLabel);
    private @Nullable String cachedTitle;
    private @Nullable IslandAction lastAction;
    public IslandEditorComponent(int width, int height, SoundControlState state, Runnable onDone, Runnable onCopyOpen) {
        super(0, 0, width, height);
        this.state = state;

        this.addWidget(new ButtonWidget(width - 60, 0, 60, 20,
                Lang.text("island.done"), button -> onDone.run()));
        this.copyButton = new ButtonWidget(width - 134, 0, 70, 20,
                Lang.text("copy.open"), button -> onCopyOpen.run());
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
                Lang.text("island.remove"), button -> onIslandAction());

        this.addWidget(sliders.volumeSlider);
        this.addWidget(sliders.frequencySlider);
        this.addWidget(sliders.testButton);
        this.addWidget(removeButton);
    }

    private static IslandAction actionFor(Identifier sound, String island) {
        if (!SoundTweaks.isSilentMode() || SoundTweaks.hasIslandOverride(sound, island)) {
            return IslandAction.REMOVE;
        }
        return SoundTweaks.resolveForTarget(sound, island).volume() > 0
                ? IslandAction.MUTE
                : IslandAction.ALLOW;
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
            cachedTitle = font.plainSubstrByWidth(
                    Lang.get("island.title", SoundNames.displayName(sound)), getWidth() - 268);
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
                Lang.text("island.select"),
                x + rightX + rightWidth / 2,
                y + HEADER_HEIGHT + (getHeight() - HEADER_HEIGHT) / 2 - 4, UiColors.MUTED);
    }

    private void renderIslandPane(GuiGraphicsExtractor guiGraphics, Font font, Identifier sound, String island, int x, int y) {
        String name = font.plainSubstrByWidth(SkyBlockIslands.displayName(island), rightWidth);
        guiGraphics.text(font, name, x + rightX, y + HEADER_HEIGHT + 4, UiColors.TITLE, true);
        boolean overridden = SoundTweaks.hasIslandOverride(sound, island);
        String status = font.plainSubstrByWidth(Lang.get(statusKey(sound, island, overridden)), rightWidth);
        guiGraphics.text(font, status, x + rightX,
                y + HEADER_HEIGHT + 16, overridden ? UiColors.ACCENT : UiColors.SUBTITLE, true);
        copyButton.active = overridden;

        IslandAction action = actionFor(sound, island);
        removeButton.active = overridden || action != IslandAction.REMOVE;
        if (action != lastAction) {
            lastAction = action;
            applyActionButton(action);
        }
        if (copyTooltipActive != overridden) {
            copyTooltipActive = overridden;
            copyButton.setTooltip(Tooltip.create(overridden ? COPY_TOOLTIP_ACTIVE : COPY_TOOLTIP_SELECT_FIRST));
        }
    }

    /**
     * An audible override means two different things depending on the base:
     * when the sound is muted everywhere the override is what allows it here,
     * but when it is already allowed everywhere the override only changes the
     * value. Those are worded apart so the line never reads as if the island
     * were granting permission it did not grant.
     */
    private static String statusKey(Identifier sound, String island, boolean overridden) {
        if (!SoundTweaks.isSilentMode()) {
            return overridden ? "island.override_set" : "island.using_everywhere";
        }
        boolean audible = SoundTweaks.resolveForTarget(sound, island).volume() > 0;
        if (overridden) {
            if (!audible) return "island.muted_here";
            return SoundTweaks.get(sound).volume() > 0
                    ? "island.allowed_custom"
                    : "island.allowed_here";
        }
        return audible ? "island.everywhere_allowed" : "island.everywhere_muted";
    }

    private void applyActionButton(IslandAction action) {
        switch (action) {
            case REMOVE -> {
                removeButton.setMessage(Lang.text("island.remove"));
                removeButton.setTooltip(Tooltip.create(Lang.text(SoundTweaks.isSilentMode()
                        ? "island.remove.tooltip.silent"
                        : "island.remove.tooltip")));
            }
            case ALLOW -> {
                removeButton.setMessage(Lang.text("island.allow"));
                removeButton.setTooltip(Tooltip.create(Lang.text("island.allow.tooltip")));
            }
            case MUTE -> {
                removeButton.setMessage(Lang.text("island.mute"));
                removeButton.setTooltip(Tooltip.create(Lang.text("island.mute.tooltip")));
            }
        }
    }

    private void onIslandAction() {
        Identifier sound = state.getSelectedId();
        String island = state.getEditorIsland();
        if (sound == null || island == null) return;
        switch (actionFor(sound, island)) {
            case REMOVE -> SoundTweaks.resetScoped(sound, island);
            case ALLOW -> SoundTweaks.setScoped(sound, island, SoundTweaks.DEFAULT);
            case MUTE -> SoundTweaks.setScoped(sound, island, SoundTweaks.MUTED);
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
        removeAllButton.setMessage(armed
                ? Lang.text("confirm", clicksLeft)
                : Lang.text("island.remove_all"));
        removeAllButton.setTooltip(Tooltip.create(armed
                ? Lang.text(clicksLeft == 1
                            ? "island.remove_all.confirm.tooltip.one"
                            : "island.remove_all.confirm.tooltip", clicksLeft)
                : Lang.text(SoundTweaks.isSilentMode()
                            ? "island.remove_all.tooltip.silent"
                            : "island.remove_all.tooltip", REMOVE_ALL_CLICKS)));
    }

    private void setWidgetsVisible(boolean visible) {
        if (this.widgetsVisible == visible) return;
        this.widgetsVisible = visible;
        sliders.setVisible(visible);
        removeButton.visible = visible;
    }

    /**
     * What the action button under the sliders offers for the selected island.
     */
    private enum IslandAction {
        REMOVE,
        ALLOW,
        MUTE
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
