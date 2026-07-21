package com.github.kdgaming0.enhancedsoundcontrol.gui.components;

import com.daqem.uilib.gui.component.EmptyComponent;
import com.daqem.uilib.gui.widget.ButtonWidget;
import com.github.kdgaming0.enhancedsoundcontrol.gui.SoundControlState;
import com.github.kdgaming0.enhancedsoundcontrol.gui.SoundNames;
import com.github.kdgaming0.enhancedsoundcontrol.sound.SoundTweaks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Footer editor for the selected sound: volume + frequency sliders, Test and
 * Reset. Slider changes write straight into SoundTweaks; the panel dirty-checks
 * the store revision to re-sync when the sound is changed from elsewhere.
 */
public class SoundEditPanel extends EmptyComponent {

    public static final int PANEL_HEIGHT = 60;

    private static final int COLOR_NAME = 0xFFFFFFFF;
    private static final int COLOR_SUBTITLE = 0xFF999999;
    private static final int COLOR_MODIFIED = 0xFFFFB020;
    private static final int COLOR_PLACEHOLDER = 0xFFAAAAAA;

    private final SoundControlState state;
    private final PercentSlider volumeSlider;
    private final PercentSlider frequencySlider;
    private final ButtonWidget testButton;
    private final ButtonWidget resetButton;

    private int lastSeenRevision = -1;
    private @Nullable Identifier lastSyncedId;
    private boolean widgetsVisible = true;

    public SoundEditPanel(int width, SoundControlState state) {
        super(0, 0, width, PANEL_HEIGHT);
        this.state = state;

        int half = (width - 4) / 2;
        this.volumeSlider = new PercentSlider(0, 34, half, 20, "Volume",
                0, SoundTweaks.MAX_VOLUME, SoundTweaks.DEFAULT_VOLUME, false,
                percent -> applySlidersToStore());
        this.frequencySlider = new PercentSlider(width - half, 34, half, 20, "Frequency",
                0, SoundTweaks.MAX_FREQUENCY, SoundTweaks.DEFAULT_FREQUENCY, true,
                percent -> applySlidersToStore());
        this.testButton = new ButtonWidget(width - 126, 6, 60, 20,
                Component.literal("Test"), button -> {
            Identifier selected = state.getSelectedId();
            // The playback hook applies the volume tweak, so the preview must not scale it again.
            if (selected != null) SoundTweaks.preview(selected);
        });
        this.resetButton = new ButtonWidget(width - 62, 6, 62, 20,
                Component.literal("Reset"), button -> {
            Identifier selected = state.getSelectedId();
            if (selected != null) SoundTweaks.reset(selected);
        });

        this.addWidget(volumeSlider);
        this.addWidget(frequencySlider);
        this.addWidget(testButton);
        this.addWidget(resetButton);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY,
                                   float partialTick, int parentWidth, int parentHeight) {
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

        Font font = Minecraft.getInstance().font;
        int textMaxWidth = width - 136;
        String name = font.plainSubstrByWidth(SoundNames.displayName(selected), textMaxWidth);
        guiGraphics.text(font, name, x, y + 7, COLOR_NAME, true);
        if (!SoundTweaks.get(selected).isDefault()) {
            guiGraphics.text(font, " *modified", x + font.width(name), y + 7, COLOR_MODIFIED, true);
        }
        String subline = SoundNames.idForDisplay(selected) + " · " + SoundNames.categoryOf(selected);
        guiGraphics.text(font, font.plainSubstrByWidth(subline, textMaxWidth), x, y + 19, COLOR_SUBTITLE, true);
    }

    private void applySlidersToStore() {
        Identifier selected = state.getSelectedId();
        if (selected != null) {
            SoundTweaks.set(selected,
                    new SoundTweaks.Tweak(volumeSlider.getPercent(), frequencySlider.getPercent()));
        }
    }

    private void setWidgetsVisible(boolean visible) {
        if (this.widgetsVisible == visible) return;
        this.widgetsVisible = visible;
        volumeSlider.visible = visible;
        frequencySlider.visible = visible;
        testButton.visible = visible;
        resetButton.visible = visible;
    }
}