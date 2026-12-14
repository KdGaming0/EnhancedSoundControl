package com.github.kdgaming0.enhancedsoundcontrol.mixin;

import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig;
import com.github.kdgaming0.enhancedsoundcontrol.playback.SoundPlayback;
import net.minecraft.client.gui.components.SubtitleOverlay;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.WeighedSoundEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * With {@link ModConfig#hideMutedSubtitles}, keeps vanilla's subtitles from showing sounds the mod made
 * silent (muted, or skipped by Frequency). Only the subtitle overlay is affected: other sound listeners,
 * including the Recent list, still hear about every sound.
 */
@Mixin(SubtitleOverlay.class)
public abstract class SubtitleOverlayMixin {

    @Inject(method = "onPlaySound", at = @At("HEAD"), cancellable = true)
            //? if <26.4 {
    private void enhancedsoundcontrol$hideSilent(SoundInstance sound, WeighedSoundEvents soundEvent, float range,
                                                 CallbackInfo ci) {
        //?} else {
    /*private void enhancedsoundcontrol$hideSilent(SoundInstance sound, WeighedSoundEvents soundEvent, float range,
                                                 boolean soundEngineLoaded, CallbackInfo ci) {
    *///?}
        if (ModConfig.hideMutedSubtitles && SoundPlayback.isSilent(sound)) {
            ci.cancel();
        }
    }
}
