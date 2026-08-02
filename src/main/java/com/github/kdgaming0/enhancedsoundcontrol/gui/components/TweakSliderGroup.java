package com.github.kdgaming0.enhancedsoundcontrol.gui.components;

import com.daqem.uilib.gui.widget.ButtonWidget;
import com.github.kdgaming0.enhancedsoundcontrol.sound.SoundTweaks;
import com.github.kdgaming0.enhancedsoundcontrol.util.Lang;
import net.minecraft.client.gui.components.Tooltip;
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

        this.volumeSlider = new PercentSlider(volumeX, volumeY, volumeWidth, 20, "slider.volume",
                0, SoundTweaks.MAX_VOLUME, SoundTweaks.DEFAULT_VOLUME, false,
                percent -> {
                    applySlidersToStore();
                    updateTestTooltip();
                });
        this.frequencySlider = new PercentSlider(frequencyX, frequencyY, frequencyWidth, 20, "slider.frequency",
                0, SoundTweaks.MAX_FREQUENCY, SoundTweaks.DEFAULT_FREQUENCY, true,
                percent -> applySlidersToStore());
        this.testButton = new SilentButton(testX, testY, testWidth, 20,
                Lang.text("test"), button -> {
            Identifier selected = sound.get();
            if (selected != null) SoundTweaks.preview(selected, testVolume());
        });

        String suffix = perIsland ? ".tooltip.island" : ".tooltip";
        volumeSlider.setTooltip(Tooltip.create(Lang.text("slider.volume" + suffix)));
        frequencySlider.setTooltip(Tooltip.create(Lang.text("slider.frequency" + suffix)));
        updateTestTooltip();
    }

    /**
     * A muted sound still previews audibly, at full volume, so you can hear what
     * you are about to allow/unmute instead of testing silence.
     */
    private int testVolume() {
        int percent = volumeSlider.getPercent();
        return percent > 0 ? percent : SoundTweaks.DEFAULT_VOLUME;
    }

    /**
     * Keeps the tooltip stating the volume Test will actually use — including
     * when that differs from the slider because the sound is muted.
     */
    private void updateTestTooltip() {
        int percent = volumeSlider.getPercent();
        testButton.setTooltip(Tooltip.create(percent > 0
                ? Lang.text("test.tooltip.level", percent)
                : Lang.text("test.tooltip.muted", SoundTweaks.DEFAULT_VOLUME)));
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
        updateTestTooltip();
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
