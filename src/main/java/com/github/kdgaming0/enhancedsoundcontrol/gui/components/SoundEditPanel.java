package com.github.kdgaming0.enhancedsoundcontrol.gui.components;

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

import java.util.Set;

/**
 * Footer editor for the selected sound. The sliders always show and edit the
 * base "Everywhere" tweak; island overrides live in the island editor sheet
 * (the "Edit per island" button). Dragging a slider is the only thing that
 * writes a value.
 */
public class SoundEditPanel extends EmptyComponent {

    private static final int BASE_HEIGHT = 60;
    private static final int SCOPE_ROW_HEIGHT = 22;

    private static final int COLOR_NAME = 0xFFFFFFFF;
    private static final int COLOR_SUBTITLE = 0xFF999999;
    private static final int COLOR_MODIFIED = 0xFFFFB020;
    private static final int COLOR_PLACEHOLDER = 0xFFAAAAAA;

    private final SoundControlState state;
    private final PercentSlider volumeSlider;
    private final PercentSlider frequencySlider;
    private final ButtonWidget testButton;
    private final ButtonWidget resetButton;
    private final @Nullable ButtonWidget islandButton;

    private final int buttonRowStart;

    private int lastSeenRevision = -1;
    private @Nullable Identifier lastSyncedId;
    private boolean widgetsVisible = true;

    public SoundEditPanel(int width, SoundControlState state, Runnable onIslandEditorOpen) {
        super(0, 0, width, panelHeight());
        this.state = state;

        boolean skyBlock = HypixelLocation.isOnSkyBlock();
        int slidersY = 34;

        int half = (width - 4) / 2;
        this.volumeSlider = new PercentSlider(0, slidersY, half, 20, "Volume",
                0, SoundTweaks.MAX_VOLUME, SoundTweaks.DEFAULT_VOLUME, false,
                percent -> applySlidersToStore());
        this.frequencySlider = new PercentSlider(width - half, slidersY, half, 20, "Frequency",
                0, SoundTweaks.MAX_FREQUENCY, SoundTweaks.DEFAULT_FREQUENCY, true,
                percent -> applySlidersToStore());

        final int gap = 4;
        int cursor = width;

        cursor -= 55;
        this.resetButton = new ButtonWidget(cursor, 6, 55, 20,
                Component.literal("Reset"), button -> {
            Identifier selected = state.getSelectedId();
            if (selected != null) SoundTweaks.resetScoped(selected, null);
        });
        cursor -= 55 + gap;
        this.testButton = new SilentButton(cursor, 6, 55, 20,
                Component.literal("Test"), button -> {
            Identifier selected = state.getSelectedId();
            if (selected != null) SoundTweaks.preview(selected, volumeSlider.getPercent());
        });

        this.addWidget(volumeSlider);
        this.addWidget(frequencySlider);
        this.addWidget(testButton);
        this.addWidget(resetButton);

        volumeSlider.setTooltip(Tooltip.create(Component.literal(
                "How loud this sound plays. 100% is vanilla, up to 200% amplifies it, 0% mutes it.")));
        frequencySlider.setTooltip(Tooltip.create(Component.literal(
                "Chance for the sound to play at all. 100% plays every time, 50% skips half, 0% never plays.")));
        testButton.setTooltip(Tooltip.create(Component.literal(
                "Play this sound once at the volume you set (ignores frequency).")));
        resetButton.setTooltip(Tooltip.create(Component.literal(skyBlock
                ? "Reset the Everywhere values back to defaults. Island overrides are kept; remove them in the island editor."
                : "Reset this sound back to defaults.")));

        if (skyBlock) {
            cursor -= 120 + gap;
            this.islandButton = new ButtonWidget(cursor, 6, 120, 20,
                    Component.literal("Edit per island"), button -> onIslandEditorOpen.run());
            this.islandButton.setTooltip(Tooltip.create(Component.literal(
                    "Give this sound different values on specific SkyBlock islands. "
                            + "The sliders below always change the Everywhere values; "
                            + "islands with an override ignore those and use their own.")));
            this.addWidget(islandButton);
        } else {
            this.islandButton = null;
        }

        this.buttonRowStart = cursor;
    }

    /**
     * The footer height the screen should reserve; taller on SkyBlock for the island row.
     */
    public static int panelHeight() {
        return BASE_HEIGHT;
    }

    /**
     * The islands with an override, e.g. "Hub" or "3 islands".
     */
    private static String overrideHint(Set<String> overrides) {
        return overrides.size() == 1
                ? SkyBlockIslands.displayName(overrides.iterator().next())
                : overrides.size() + " islands";
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick, int parentWidth, int parentHeight) {
        int x = getTotalX();
        int y = getTotalY();
        int width = getWidth();

        Identifier selected = state.getSelectedId();
        if (selected == null) {
            setWidgetsVisible(false);
            guiGraphics.centeredText(Minecraft.getInstance().font,
                    Component.literal("Select a sound above to edit it."),
                    x + width / 2, y + getHeight() / 2 - 4, COLOR_PLACEHOLDER);
            return;
        }

        setWidgetsVisible(true);
        if (lastSeenRevision != SoundTweaks.revision() || !selected.equals(lastSyncedId)) {
            SoundTweaks.Tweak tweak = SoundTweaks.get(selected);
            volumeSlider.setPercent(tweak.volume());
            frequencySlider.setPercent(tweak.frequency());
            lastSeenRevision = SoundTweaks.revision();
            lastSyncedId = selected;
        }

        Set<String> overrides = SoundTweaks.islandModes(selected);
        if (islandButton != null) {
            islandButton.setMessage(Component.literal(overrides.isEmpty()
                    ? "Edit per island" : "Edit per island (" + overrides.size() + ")"));
        }

        Font font = Minecraft.getInstance().font;
        int textMaxWidth = buttonRowStart - 10;
        String name = font.plainSubstrByWidth(SoundNames.displayName(selected), textMaxWidth);
        guiGraphics.text(font, name, x, y + 7, COLOR_NAME, true);

        int markerX = x + font.width(name);
        boolean modified = !SoundTweaks.get(selected).isDefault();
        resetButton.active = modified;
        if (modified) {
            String marker = " *modified";
            guiGraphics.text(font, marker, markerX, y + 7, COLOR_MODIFIED, true);
            markerX += font.width(marker);
        }
        if (!overrides.isEmpty()) {
            guiGraphics.text(font, " *edited on " + overrideHint(overrides),
                    markerX, y + 7, COLOR_MODIFIED, true);
        }

        String subline = SoundNames.idForDisplay(selected) + " · " + SoundNames.categoryOf(selected);
        guiGraphics.text(font, font.plainSubstrByWidth(subline, textMaxWidth), x, y + 19, COLOR_SUBTITLE, true);
    }

    private void applySlidersToStore() {
        Identifier selected = state.getSelectedId();
        if (selected == null) return;
        SoundTweaks.setScoped(selected, null,
                new SoundTweaks.Tweak(volumeSlider.getPercent(), frequencySlider.getPercent()));
    }

    private void setWidgetsVisible(boolean visible) {
        if (this.widgetsVisible == visible) return;
        this.widgetsVisible = visible;
        volumeSlider.visible = visible;
        frequencySlider.visible = visible;
        testButton.visible = visible;
        resetButton.visible = visible;
        if (islandButton != null) islandButton.visible = visible;
    }
}
