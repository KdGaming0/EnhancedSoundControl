package com.github.kdgaming0.enhancedsoundcontrol.mixin;

import com.github.kdgaming0.enhancedsoundcontrol.config.EnhancedSoundControlConfig;
import com.github.kdgaming0.enhancedsoundcontrol.sound.SoundTweaks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The playback hook. Volume wraps the internal calculateVolume(float, SoundSource)
 * at both call sites, which covers the initial channel gain, ticking-sound updates,
 * and category refreshes, and (unlike SoundInstance#getVolume, which vanilla clamps
 * to [0,1] and reuses for attenuation) genuinely amplifies above 100%. WrapOperation
 * is used so the hook chains with other mods wrapping the same call.
 *
 * <p>Both hooks resolve SoundTweaks.getEffective, which picks the SkyBlock
 * island override when the player is on that island and the base tweak
 * otherwise, so island volume changes apply live to ticking sounds too.
 */
@Mixin(SoundEngine.class)
public abstract class SoundEngineMixin {

    /**
     * Frequency roll results, keyed by instance identity; entries vanish when the sound is GC'd.
     * Every rolled instance is cached, not just looping ones: the volume hook re-runs each tick
     * for ticking sounds, so the verdict has to outlive the single play() call that produced it,
     * or a suppressed sound would flicker in and out. Only reached for frequency < 100, so
     * untouched sounds never take an entry.
     */
    @Unique
    private static final Map<SoundInstance, Boolean> enhancedsoundcontrol$ROLL_CACHE = Collections.synchronizedMap(new WeakHashMap<>());

    @Unique
    private static boolean enhancedsoundcontrol$roll(int frequencyPercent) {
        if (frequencyPercent >= SoundTweaks.MAX_FREQUENCY) return true;
        if (frequencyPercent <= 0) return false;
        return ThreadLocalRandom.current().nextInt(100) < frequencyPercent;
    }

    /**
     * Records the roll only — the silencing itself happens in the volume hook, so that
     * SoundEngine gets far enough into play() to notify its listeners. See the class javadoc.
     */
    @Inject(method = "play", at = @At("HEAD"))
    private void enhancedsoundcontrol$rollFrequency(SoundInstance instance, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        // Previews skip the frequency roll so the Test button always makes a sound.
        if (!EnhancedSoundControlConfig.modEnabled || SoundTweaks.isPreview(instance)) {
            return;
        }
        SoundTweaks.Tweak tweak = SoundTweaks.getEffective(instance.getIdentifier());

        if (tweak == null || tweak.frequency() >= SoundTweaks.MAX_FREQUENCY) {
            return;
        }

        if (instance.isLooping() && !EnhancedSoundControlConfig.reRollLoopingSounds) {
            // Roll once per instance so a looping sound keeps its result for its lifetime.
            enhancedsoundcontrol$ROLL_CACHE.computeIfAbsent(instance, key -> enhancedsoundcontrol$roll(tweak.frequency()));
        } else {
            // A re-queued instance overwrites its previous verdict; one-shots only get here once.
            enhancedsoundcontrol$ROLL_CACHE.put(instance, enhancedsoundcontrol$roll(tweak.frequency()));
        }
    }

    @WrapOperation(method = {"play", "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F"))
    private float enhancedsoundcontrol$scaleVolume(SoundEngine engine, float volume, SoundSource source, Operation<Float> original, SoundInstance instance) {
        float vanilla = original.call(engine, volume, source);
        if (!EnhancedSoundControlConfig.modEnabled) {
            return vanilla;
        }
        // Test previews play at the exact volume the sliders show, regardless of which island the player is standing on.
        if (SoundTweaks.isPreview(instance)) {
            return vanilla * (SoundTweaks.previewVolume() / 100.0F);
        }
        SoundTweaks.Tweak tweak = SoundTweaks.getEffective(instance.getIdentifier());
        if (tweak == null) {
            return vanilla;
        }
        if (tweak.frequency() < SoundTweaks.MAX_FREQUENCY
                && Boolean.FALSE.equals(enhancedsoundcontrol$ROLL_CACHE.get(instance))) {
            return 0.0F;
        }
        if (tweak.volume() == SoundTweaks.DEFAULT_VOLUME) {
            return vanilla;
        }
        return vanilla * (tweak.volume() / 100.0F);
    }
}