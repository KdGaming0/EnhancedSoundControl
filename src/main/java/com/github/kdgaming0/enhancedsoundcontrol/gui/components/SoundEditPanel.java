package com.github.kdgaming0.enhancedsoundcontrol.gui.components;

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

import java.util.Set;

/**
 * Footer editor for the selected sound. The sliders always show and edit the
 * base "Everywhere" tweak; island overrides live in the island editor sheet
 * (the "Edit per island" button). Dragging a slider is the only thing that
 * writes a value.
 */
public class SoundEditPanel extends EmptyComponent {

    private static final int BASE_HEIGHT = 60;

    private final SoundControlState state;
    private final TweakSliderGroup sliders;
    private final ButtonWidget resetButton;
    private final @Nullable ButtonWidget islandButton;

    private final int buttonRowStart;

    private boolean widgetsVisible = true;

    // Header strings/widths are rebuilt only when the tweak revision or the
    // selection changes; everything else is drawn from these caches per frame.
    private int lastRevision = -1;
    private @Nullable Identifier lastCachedId;
    private String cachedName = "";
    private int cachedNameWidth;
    private boolean cachedModified;
    private int cachedModifiedWidth;
    private String cachedOverridesText = "";
    private String cachedSubline = "";

    public SoundEditPanel(int width, SoundControlState state, Runnable onIslandEditorOpen) {
        super(0, 0, width, panelHeight());
        this.state = state;

        boolean skyBlock = HypixelLocation.isOnSkyBlock();
        int slidersY = 34;

        final int gap = 4;
        int cursor = width;

        cursor -= 55;
        this.resetButton = new ButtonWidget(cursor, 6, 55, 20,
                Component.literal("Reset"), button -> {
            Identifier selected = state.getSelectedId();
            if (selected != null) SoundTweaks.resetScoped(selected, null);
        });
        cursor -= 55 + gap;

        int half = (width - 4) / 2;
        this.sliders = new TweakSliderGroup(state::getSelectedId, () -> null, false,
                0, slidersY, half,
                width - half, slidersY, half,
                cursor, 6, 55);

        this.addWidget(sliders.volumeSlider);
        this.addWidget(sliders.frequencySlider);
        this.addWidget(sliders.testButton);
        this.addWidget(resetButton);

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
                    x + width / 2, y + getHeight() / 2 - 4, UiColors.MUTED);
            return;
        }

        setWidgetsVisible(true);
        sliders.sync();

        Font font = Minecraft.getInstance().font;
        if (lastRevision != SoundTweaks.revision() || !selected.equals(lastCachedId)) {
            lastRevision = SoundTweaks.revision();
            lastCachedId = selected;
            refreshCache(selected, font);
        }

        guiGraphics.text(font, cachedName, x, y + 7, UiColors.TITLE, true);
        int markerX = x + cachedNameWidth;
        resetButton.active = cachedModified;
        if (cachedModified) {
            guiGraphics.text(font, " *modified", markerX, y + 7, UiColors.ACCENT, true);
            markerX += cachedModifiedWidth;
        }
        if (!cachedOverridesText.isEmpty()) {
            guiGraphics.text(font, cachedOverridesText, markerX, y + 7, UiColors.ACCENT, true);
        }
        guiGraphics.text(font, cachedSubline, x, y + 19, UiColors.SUBTITLE, true);
    }

    private void refreshCache(Identifier selected, Font font) {
        int textMaxWidth = buttonRowStart - 10;
        cachedName = font.plainSubstrByWidth(SoundNames.displayName(selected), textMaxWidth);
        cachedNameWidth = font.width(cachedName);
        cachedModified = !SoundTweaks.get(selected).isDefault();
        cachedModifiedWidth = cachedModified ? font.width(" *modified") : 0;

        Set<String> overrides = SoundTweaks.islandModes(selected);
        cachedOverridesText = overrides.isEmpty() ? "" : " *edited on " + overrideHint(overrides);
        if (islandButton != null) {
            islandButton.setMessage(Component.literal(overrides.isEmpty()
                    ? "Edit per island" : "Edit per island (" + overrides.size() + ")"));
        }

        String subline = SoundNames.idForDisplay(selected) + " · " + SoundNames.categoryOf(selected);
        cachedSubline = font.plainSubstrByWidth(subline, textMaxWidth);
    }

    private void setWidgetsVisible(boolean visible) {
        if (this.widgetsVisible == visible) return;
        this.widgetsVisible = visible;
        sliders.setVisible(visible);
        resetButton.visible = visible;
        if (islandButton != null) islandButton.visible = visible;
    }
}
