package com.github.kdgaming0.enhancedsoundcontrol.mixin;

import eu.midnightdust.lib.config.AutoCommand;
import org.spongepowered.asm.mixin.Mixin;

//? if neoforge && >=26.4 {
/*import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
*///?}

/**
 * Workaround for MidnightLib 1.10.0+26.4-neoforge: on NeoForge, MidnightLib calls
 * {@link AutoCommand#onInitializeServer()} during client setup, registering {@code /midnightconfig} with
 * raw Brigadier {@code BoolArgumentType}, which Minecraft 26.4's {@code SerializableArgument} rejects
 * when loading a singleplayer world. Remove once MidnightLib fixes this upstream.
 */
@Mixin(value = AutoCommand.class, remap = false)
public abstract class AutoCommandMixin {

    //? if neoforge && >=26.4 {
    /*@Inject(method = "onInitializeServer", at = @At("HEAD"), cancellable = true, require = 0)
    private void enhancedsoundcontrol$skipBrokenAutoCommand(CallbackInfo ci) {
        ci.cancel();
    }
    *///?}
}
