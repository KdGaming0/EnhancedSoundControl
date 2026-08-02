package com.github.kdgaming0.enhancedsoundcontrol.gui.components;

import com.github.kdgaming0.enhancedsoundcontrol.gui.UiColors;
import com.github.kdgaming0.enhancedsoundcontrol.hypixel.SkyBlockIslands;
import com.github.kdgaming0.enhancedsoundcontrol.sound.SoundTweaks;
import com.github.kdgaming0.enhancedsoundcontrol.util.Lang;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Drawing shared by the island-editor and copy-sheet rows.
 */
final class IslandRows {

    private IslandRows() {
    }

    /**
     * Island display name plus the green " (here)" marker for the island the player is on.
     */
    static void drawName(GuiGraphicsExtractor guiGraphics, Font font, int textX, int textY, String mode, boolean here) {
        String name = SkyBlockIslands.displayName(mode);
        guiGraphics.text(font, name, textX, textY, UiColors.TITLE, false);
        if (here) {
            guiGraphics.text(font, Lang.get("island.here"), textX + font.width(name), textY, UiColors.HERE, false);
        }
    }

    /**
     * Right-aligned stored-override summary, so every customization of the
     * sound is visible at a glance. Draws nothing when the island has no override.
     */
    static void drawSummary(GuiGraphicsExtractor guiGraphics, Font font, @Nullable Identifier sound, String mode, int x, int width, int textY) {
        if (sound == null) return;
        String summary = SoundTweaks.getScoped(sound, mode).summarize();
        if (summary.isEmpty() && SoundTweaks.hasIslandOverride(sound, mode)) {
            summary = Lang.get(SoundTweaks.isSilentMode() ? "island.muted" : "island.vanilla");
        }
        if (!summary.isEmpty()) {
            guiGraphics.text(font, summary, x + width - 5 - font.width(summary), textY,
                    UiColors.MUTED, false);
        }
    }
}
