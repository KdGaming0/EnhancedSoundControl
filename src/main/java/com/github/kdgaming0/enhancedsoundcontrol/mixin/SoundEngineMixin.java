package com.github.kdgaming0.enhancedsoundcontrol.mixin;

import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig;
import com.github.kdgaming0.enhancedsoundcontrol.playback.SoundPlayback;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundTweak;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import it.unimi.dsi.fastutil.objects.Object2FloatMap;
import net.minecraft.client.Options;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Applies each sound's Volume and Frequency. (Volumes above 100% also need {@link ChannelMixin}.)
 *
 * <p>Vanilla turns a sound's volume into a channel gain in {@code calculateVolume(float, SoundSource)}:
 * {@code clamp(volume) × clamp(category × Master) × gainBySource}. It is called when a sound starts
 * ({@code play}) and again whenever it is recalculated ({@code calculateVolume(SoundInstance)}: every
 * tick for ticking sounds, and when a category slider moves), and both callers take the sound as their
 * first argument. Wrapping that one call in both places covers every path.
 *
 * <p>Muting by returning 0 rather than cancelling {@code play} matters: {@code play} tells its sound
 * listeners (other mods' timers and alerts) about a sound before working out its volume, and skips a
 * zero-volume one-shot without allocating a channel. One limit, from vanilla: a looping sound is told to
 * listeners again every 10 ticks only while its volume is above 0, so a muted loop is reported once, when
 * it starts.
 */
@Mixin(SoundEngine.class)
public abstract class SoundEngineMixin {

    @Shadow
    @Final
    private Options options;

    @Shadow
    @Final
    private Object2FloatMap<SoundSource> gainBySource;

    @WrapOperation(
            //? if neoforge && >=26.3 {
            /*method = {"playWithoutEvent", "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F"},
            *///?} else {
            method = {"play", "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F"},
            //?}
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F"),
            require = 2)
    private float enhancedsoundcontrol$applyTweak(SoundEngine engine, float volume, SoundSource source,
                                                  Operation<Float> vanilla,
                                                  @Local(argsOnly = true, name = "instance") SoundInstance instance) {
        SoundTweak tweak = SoundPlayback.tweakFor(instance);
        if (tweak == null) {
            return vanilla.call(engine, volume, source);
        }
        if (!SoundPlayback.passesFrequency(instance, volume, tweak)) {
            return 0.0F;
        }
        float base = SoundPlayback.hasOwnVolume(tweak)
                ? enhancedsoundcontrol$listedBase(engine, volume, source, vanilla)
                : vanilla.call(engine, volume, source);
        return SoundPlayback.scale(base, tweak);
    }

    /**
     * The gain a sound with its own volume is a percentage of, per {@link ModConfig#listedVolumeBase}.
     */
    @Unique
    private float enhancedsoundcontrol$listedBase(SoundEngine engine, float volume, SoundSource source,
                                                  Operation<Float> vanilla) {
        float own = Math.clamp(volume, 0.0F, 1.0F) * gainBySource.getFloat(source);
        return switch (ModConfig.listedVolumeBase) {
            case VANILLA_SLIDERS -> vanilla.call(engine, volume, source);
            case MASTER_ONLY -> own * Math.clamp(options.getFinalSoundSourceVolume(SoundSource.MASTER), 0.0F, 1.0F);
            case NONE -> own;
        };
    }
}
