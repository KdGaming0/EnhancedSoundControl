package com.github.kdgaming0.enhancedsoundcontrol.gui.components;

import com.daqem.uilib.gui.widget.ButtonWidget;
import com.github.kdgaming0.enhancedsoundcontrol.sound.SoundTweaks;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * The volume/frequency slider pair plus Test button shared by the footer edit
 * panel and the island editor, bound to one (sound, scope) target. Dragging a
 * slider is the only thing that writes a value; {@link #sync()} re-reads the
 * store only when the tweak revision or the target changed, so programmatic
 * slider updates never clobber freshly made edits.
 */
final class TweakSliderGroup {

    final PercentSlider volumeSlider;
    final PercentSlider frequencySlider;
    final ButtonWidget testButton;

    private final Supplier<@Nullable Identifier> sound;
    private final Supplier<@Nullable String> scope;
    // The island editor must never write while no island is picked; the base
    // ("Everywhere") panel legitimately writes with a null scope.
    private final boolean requireScope;

    private int lastSeenRevision = -1;
    private @Nullable Identifier lastSound;
    private @Nullable String lastScope;
    private boolean everSynced;

    TweakSliderGroup(Supplier<@Nullable Identifier> sound, Supplier<@Nullable String> scope,
                     boolean perIsland,
                     int volumeX, int volumeY, int volumeWidth,
                     int frequencyX, int frequencyY, int frequencyWidth,
                     int testX, int testY, int testWidth) {
        this.sound = sound;
        this.scope = scope;
        this.requireScope = perIsland;

        this.volumeSlider = new PercentSlider(volumeX, volumeY, volumeWidth, 20, "Volume",
                0, SoundTweaks.MAX_VOLUME, SoundTweaks.DEFAULT_VOLUME, false,
                percent -> applySlidersToStore());
        this.frequencySlider = new PercentSlider(frequencyX, frequencyY, frequencyWidth, 20, "Frequency",
                0, SoundTweaks.MAX_FREQUENCY, SoundTweaks.DEFAULT_FREQUENCY, true,
                percent -> applySlidersToStore());
        this.testButton = new SilentButton(testX, testY, testWidth, 20,
                Component.literal("Test"), button -> {
            Identifier selected = sound.get();
            if (selected != null) SoundTweaks.preview(selected, volumeSlider.getPercent());
        });

        volumeSlider.setTooltip(Tooltip.create(Component.literal(perIsland
                ? "How loud this sound plays on this island. 100% is vanilla, up to 200% amplifies it, 0% mutes it."
                : "How loud this sound plays. 100% is vanilla, up to 200% amplifies it, 0% mutes it.")));
        frequencySlider.setTooltip(Tooltip.create(Component.literal(perIsland
                ? "Chance for the sound to play on this island. 100% plays every time, 50% skips about half, 0% never plays."
                : "Chance for the sound to play at all. 100% plays every time, 50% skips half, 0% never plays.")));
        testButton.setTooltip(Tooltip.create(Component.literal(perIsland
                ? "Play this sound once at the volume shown above (ignores frequency)."
                : "Play this sound once at the volume you set (ignores frequency).")));
    }

    /**
     * Call from extractRenderState once the target is valid (sound selected,
     * and for the island editor an island picked).
     */
    void sync() {
        Identifier selected = sound.get();
        if (selected == null) return;
        String mode = scope.get();
        if (everSynced && lastSeenRevision == SoundTweaks.revision()
                && selected.equals(lastSound) && Objects.equals(mode, lastScope)) {
            return;
        }
        SoundTweaks.Tweak tweak = SoundTweaks.resolveForTarget(selected, mode);
        volumeSlider.setPercent(tweak.volume());
        frequencySlider.setPercent(tweak.frequency());
        lastSeenRevision = SoundTweaks.revision();
        lastSound = selected;
        lastScope = mode;
        everSynced = true;
    }

    void setVisible(boolean visible) {
        volumeSlider.visible = visible;
        frequencySlider.visible = visible;
        testButton.visible = visible;
    }

    private void applySlidersToStore() {
        Identifier selected = sound.get();
        String mode = scope.get();
        if (selected == null || (requireScope && mode == null)) return;
        SoundTweaks.setScoped(selected, mode,
                new SoundTweaks.Tweak(volumeSlider.getPercent(), frequencySlider.getPercent()));
    }
}
