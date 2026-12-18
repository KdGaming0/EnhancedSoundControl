package com.github.kdgaming0.enhancedsoundcontrol.heard;

import com.github.kdgaming0.enhancedsoundcontrol.playback.SoundPreview;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Records every sound the game starts into a {@link PlayLog}, with where it played and what was there.
 *
 * <p>A vanilla {@link SoundEventListener} (the hook subtitles use): it hears every sound as it starts,
 * including ones this mod mutes or skips, so they can still be found. Runs on the client thread.
 */
public final class PlayRecorder implements SoundEventListener {

    private static final double NEAR_ENTITY_RANGE = 2.0;
    private static final double NEAR_ENTITY_RANGE_SQR = NEAR_ENTITY_RANGE * NEAR_ENTITY_RANGE;
    private static final double AT_PLAYER_RANGE = 0.25;

    private static final PlayContext AT_PLAYER_EMPTY_HAND = new PlayContext(null, null, true, null);
    private static final EntityTypeTest<Entity, Entity> ANY_ENTITY = EntityTypeTest.forClass(Entity.class);
    private static final Predicate<Entity> ALIVE = Entity::isAlive;

    private final PlayLog log;
    private final BlockPos.MutableBlockPos blockPos = new BlockPos.MutableBlockPos();
    private final List<Entity> entityScratch = new ArrayList<>();
    private final Map<Block, PlayContext> blockContextCache = new IdentityHashMap<>();

    public PlayRecorder(PlayLog log) {
        this.log = log;
    }

    @Override
            //? if <26.4 {
    public void onPlaySound(@NotNull SoundInstance instance, @NotNull WeighedSoundEvents events, float range) {
        //?} else
        //public void onPlaySound(@NotNull SoundInstance instance, @NotNull WeighedSoundEvents events, float range, boolean soundEngineLoaded) {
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

    private PlayContext contextAt(ClientLevel level, @Nullable LocalPlayer player, Vec3 position) {
        double x = position.x;
        double y = position.y;
        double z = position.z;

        if (player != null) {
            AABB box = player.getBoundingBox();
            if (x >= box.minX - AT_PLAYER_RANGE && x < box.maxX + AT_PLAYER_RANGE
                    && y >= box.minY - AT_PLAYER_RANGE && y < box.maxY + AT_PLAYER_RANGE
                    && z >= box.minZ - AT_PLAYER_RANGE && z < box.maxZ + AT_PLAYER_RANGE) {
                ItemStack held = player.getMainHandItem();
                if (held.isEmpty()) {
                    return AT_PLAYER_EMPTY_HAND;
                }
                return new PlayContext(null, null, true, held.getHoverName());
            }
        }

        Entity near = nearestEntity(level, player, position);
        if (near != null) {
            return new PlayContext(near.getName(), null, false, null);
        }

        blockPos.set(Mth.floor(x), Mth.floor(y), Mth.floor(z));
        BlockState block = level.getBlockState(blockPos);
        if (block.isAir()) {
            return PlayContext.NONE;
        }
        return blockContext(block.getBlock());
    }

    private PlayContext blockContext(Block block) {
        PlayContext cached = blockContextCache.get(block);
        if (cached == null) {
            cached = new PlayContext(null, block.getName(), false, null);
            blockContextCache.put(block, cached);
        }
        return cached;
    }

    /**
     * The closest entity, other than the player, whose bounding box is within range of the sound.
     */
    private @Nullable Entity nearestEntity(ClientLevel level, @Nullable Entity player, Vec3 position) {
        if (level.getEntityCount() <= (player != null ? 1 : 0)) {
            return null;
        }
        AABB search = new AABB(
                position.x - NEAR_ENTITY_RANGE, position.y - NEAR_ENTITY_RANGE, position.z - NEAR_ENTITY_RANGE,
                position.x + NEAR_ENTITY_RANGE, position.y + NEAR_ENTITY_RANGE, position.z + NEAR_ENTITY_RANGE);
        entityScratch.clear();
        level.getEntities(ANY_ENTITY, search, ALIVE, entityScratch);
        Entity nearest = null;
        double nearestDistance = NEAR_ENTITY_RANGE_SQR;
        for (int i = 0, size = entityScratch.size(); i < size; i++) {
            Entity entity = entityScratch.get(i);
            if (entity == player) {
                continue;
            }
            double distance = entity.getBoundingBox().distanceToSqr(position);
            if (distance <= nearestDistance) {
                nearest = entity;
                nearestDistance = distance;
            }
        }
        entityScratch.clear();
        return nearest;
    }
}
