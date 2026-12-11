package com.github.kdgaming0.enhancedsoundcontrol.heard;

import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * The sounds heard this session: the latest {@value #MAX_PLAYS} positional plays (stored in a compact
 * ring buffer for {@code SoundFinder} without retaining {@link PlayContext} components), and a summary
 * for each of the latest Recent List Size different sounds (older ones are forgotten to save memory).
 * Kept in memory only. Used on the client thread, where sounds start and the menu runs.
 */
public final class PlayLog {

    public static final int MAX_PLAYS = 512;
    private static final int RING_MASK = MAX_PLAYS - 1;

    @FunctionalInterface
    public interface SpotConsumer {
        void accept(Vec3 position, long time);
    }

    private final Identifier[] ringId = new Identifier[MAX_PLAYS];
    private final Vec3[] ringPos = new Vec3[MAX_PLAYS];
    private final long[] ringTime = new long[MAX_PLAYS];
    private int ringHead;
    private int ringCount;

    private final LinkedHashMap<Identifier, HeardSound> sounds = new LinkedHashMap<>();
    private int version;
    private int world;

    public void record(SoundPlay play) {
        Vec3 pos = play.position();
        if (pos != null && play.world() == world) {
            int slot = ringHead;
            ringId[slot] = play.id();
            ringPos[slot] = pos;
            ringTime[slot] = play.time();
            ringHead = (slot + 1) & RING_MASK;
            if (ringCount < MAX_PLAYS) {
                ringCount++;
            }
        }

        Identifier id = play.id();
        HeardSound heard = sounds.get(id);
        if (heard == null) {
            heard = new HeardSound(id);
        }
        heard.add(play);
        sounds.putLast(id, heard);
        while (sounds.size() > ModConfig.recentListSize) {
            sounds.pollFirstEntry();
        }
        version++;
    }

    /**
     * The latest kept position of {@code id} in the current world, or null when none is in the log.
     */
    public @Nullable Vec3 latestPosition(Identifier id) {
        for (int i = 0; i < ringCount; i++) {
            int slot = (ringHead - 1 - i) & RING_MASK;
            if (ringId[slot].equals(id)) {
                return ringPos[slot];
            }
        }
        return null;
    }

    /**
     * Calls {@code consumer} for each positional play of {@code id} in this world that started at or after
     * {@code time}, newest first.
     */
    public void forEachSpotSince(Identifier id, long time, SpotConsumer consumer) {
        for (int i = 0; i < ringCount; i++) {
            int slot = (ringHead - 1 - i) & RING_MASK;
            long playTime = ringTime[slot];
            if (playTime < time) {
                return;
            }
            if (ringId[slot].equals(id)) {
                consumer.accept(ringPos[slot], playTime);
            }
        }
    }

    /**
     * Whether {@code id} has played at a position in this world at or after {@code time}.
     */
    public boolean hasPlayedSince(Identifier id, long time) {
        for (int i = 0; i < ringCount; i++) {
            int slot = (ringHead - 1 - i) & RING_MASK;
            if (ringTime[slot] < time) {
                return false;
            }
            if (ringId[slot].equals(id)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether any sound has been heard this session.
     */
    public boolean hasHeard() {
        return !sounds.isEmpty();
    }

    /**
     * Every sound heard this session, the most recently played first.
     */
    public List<HeardSound> heardSounds() {
        return List.copyOf(sounds.sequencedValues().reversed());
    }

    public @Nullable HeardSound heard(Identifier id) {
        return sounds.get(id);
    }

    /**
     * Every category a sound has been played in this session; empty if it hasn't been heard.
     */
    public Set<SoundSource> heardCategories(Identifier id) {
        HeardSound heard = sounds.get(id);
        return heard != null ? heard.categories() : Collections.emptySet();
    }

    /**
     * Starts a new world: forgets the plays, and each sound's last play stops counting as here, since its
     * position means nothing in another world. The categories a sound was heard in stay true.
     */
    public void clearPlays() {
        Arrays.fill(ringId, null);
        Arrays.fill(ringPos, null);
        ringHead = 0;
        ringCount = 0;
        world++;
        version++;
    }

    public int world() {
        return world;
    }

    public boolean isHere(SoundPlay play) {
        return play.position() != null && play.world() == world;
    }

    public int version() {
        return version;
    }
}
