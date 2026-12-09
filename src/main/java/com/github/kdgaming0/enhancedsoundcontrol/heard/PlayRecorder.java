package com.github.kdgaming0.enhancedsoundcontrol.heard;

import com.github.kdgaming0.enhancedsoundcontrol.playback.SoundPreview;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Records every sound the game starts into a {@link PlayLog}, with where it played and what was there.
 *
 * <p>A vanilla {@link SoundEventListener} (the hook subtitles use): it hears every sound as it starts,
 * including ones this mod mutes or skips, so they can still be found. Runs on the client thread.
 */
public final class PlayRecorder implements SoundEventListener {

    private static final double NEAR_ENTITY_RANGE = 2.0;
    private static final double AT_PLAYER_RANGE = 0.25;

    private final PlayLog log;

    public PlayRecorder(PlayLog log) {
        this.log = log;
    }

    @Override
    public void onPlaySound(@NotNull SoundInstance instance, @NotNull WeighedSoundEvents events, float range) {
        if (SoundPreview.isPreview(instance)) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        Vec3 position = instance.isRelative() ? null : new Vec3(instance.getX(), instance.getY(), instance.getZ());
        PlayContext context = level != null && position != null
                ? contextAt(level, minecraft.player, position)
                : PlayContext.NONE;
        log.record(new SoundPlay(instance.getIdentifier(), instance.getSource(), position, log.world(),
                Util.getMillis(), context));
    }

    private static PlayContext contextAt(ClientLevel level, @Nullable LocalPlayer player, Vec3 position) {
        boolean atPlayer = player != null
                && player.getBoundingBox().inflate(AT_PLAYER_RANGE).contains(position);
        Component heldItem = null;
        if (atPlayer) {
            ItemStack held = player.getMainHandItem();
            heldItem = held.isEmpty() ? null : held.getHoverName();
        }
        Entity near = nearestEntity(level, player, position);
        BlockState block = level.getBlockState(BlockPos.containing(position));
        return new PlayContext(near != null ? near.getName() : null,
                block.isAir() ? null : block.getBlock().getName(), atPlayer, heldItem);
    }

    /**
     * The closest entity, other than the player, whose bounding box is within range of the sound.
     */
    private static @Nullable Entity nearestEntity(ClientLevel level, @Nullable Entity player, Vec3 position) {
        AABB search = AABB.ofSize(position, 2 * NEAR_ENTITY_RANGE, 2 * NEAR_ENTITY_RANGE, 2 * NEAR_ENTITY_RANGE);
        Entity nearest = null;
        double nearestDistance = NEAR_ENTITY_RANGE * NEAR_ENTITY_RANGE;
        for (Entity entity : level.getEntities(player, search, Entity::isAlive)) {
            double distance = entity.getBoundingBox().distanceToSqr(position);
            if (distance <= nearestDistance) {
                nearest = entity;
                nearestDistance = distance;
            }
        }
        return nearest;
    }
}
