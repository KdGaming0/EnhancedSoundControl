package com.github.kdgaming0.enhancedsoundcontrol.heard;

import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One sound starting.
 *
 * @param category the category it was played in, which the code playing it chose
 * @param position where it played, or null for sounds without a position (music, UI)
 * @param world    which world it played in, as {@link PlayLog#world()} numbered it
 * @param time     when it started, in {@code Util.getMillis()} time
 */
public record SoundPlay(Identifier id, SoundSource category, @Nullable Vec3 position, int world, long time,
                        PlayContext context) {
}
