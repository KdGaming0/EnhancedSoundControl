package com.github.kdgaming0.enhancedsoundcontrol.heard;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * What was around a sound when it started: hints for finding out what made it, never a claim. Gathered
 * once, as the sound starts, because what the server does with a sound's name can't be trusted, but
 * where it played can.
 *
 * @param nearEntity the nearest other entity within 2 blocks of the sound
 * @param block      the block at the sound's position, unless air
 * @param atPlayer   whether the sound played at the player's own position
 * @param heldItem   the item in the player's main hand, only when {@code atPlayer}
 */
public record PlayContext(@Nullable Component nearEntity, @Nullable Component block, boolean atPlayer,
                          @Nullable Component heldItem) {

    /**
     * For sounds with no position (music, UI).
     */
    public static final PlayContext NONE = new PlayContext(null, null, false, null);
}
