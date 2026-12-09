package com.github.kdgaming0.enhancedsoundcontrol.mixin;

import com.github.kdgaming0.enhancedsoundcontrol.playback.GainLimit;
import com.mojang.blaze3d.audio.Channel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Raises a channel's gain limit the first time it is given a volume above 100%.
 *
 * <p>Every volume the game sets goes through {@code setVolume}: when a sound starts, every tick for
 * ticking sounds, and when a vanilla slider moves. So a sound pushed above 100% while it plays (an edit in
 * the menu, an island change) gets the raised limit too. Each sound gets a new OpenAL source that is
 * deleted when it ends, so a raised limit never needs putting back. Runs on the sound thread.
 */
@Mixin(Channel.class)
public abstract class ChannelMixin {

    @Shadow
    @Final
    private int source;

    @Unique
    private boolean enhancedsoundcontrol$limitRaised;

    @Inject(method = "setVolume", at = @At("HEAD"))
    private void enhancedsoundcontrol$raiseLimit(float volume, CallbackInfo ci) {
        if (volume > 1.0F && !enhancedsoundcontrol$limitRaised) {
            enhancedsoundcontrol$limitRaised = true;
            GainLimit.raise(source);
        }
    }
}
