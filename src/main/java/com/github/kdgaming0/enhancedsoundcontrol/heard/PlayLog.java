package com.github.kdgaming0.enhancedsoundcontrol.heard;

import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Consumer;

/**
 * The sounds heard this session: the latest {@value #MAX_PLAYS} plays, and a summary per sound. Kept in
 * memory only. Used on the client thread, where sounds start and the menu runs.
 */
public final class PlayLog {

    public static final int MAX_PLAYS = 512;

    private final Deque<SoundPlay> plays = new ArrayDeque<>(MAX_PLAYS);
    private final Map<Identifier, HeardSound> sounds = new HashMap<>();
    private int version;
    private int world;

    public void record(SoundPlay play) {
        if (plays.size() == MAX_PLAYS) {
            plays.removeLast();
        }
        plays.addFirst(play);
        sounds.computeIfAbsent(play.id(), HeardSound::new).add(play);
        version++;
    }

    /**
     * The most recent play, or null when nothing has played.
     */
    public @Nullable SoundPlay latest() {
        return plays.peekFirst();
    }

    /**
     * A copy of the latest plays, newest first.
     */
    public List<SoundPlay> plays() {
        return List.copyOf(plays);
    }

    /**
     * The latest kept play of {@code id}, or null when none is in the log (never heard, or left this world).
     */
    public @Nullable SoundPlay latestPlay(Identifier id) {
        for (SoundPlay play : plays) {
            if (play.id().equals(id)) {
                return play;
            }
        }
        return null;
    }

    /**
     * Calls {@code action} for each kept play that started at or after {@code time}, newest first.
     */
    public void forEachPlaySince(long time, Consumer<SoundPlay> action) {
        for (SoundPlay play : plays) {
            if (play.time() < time) {
                return;
            }
            action.accept(play);
        }
    }

    /**
     * Every sound heard this session, the most recently played first.
     */
    public List<HeardSound> heardSounds() {
        return sounds.values().stream()
                .sorted(Comparator.comparingLong((HeardSound sound) -> sound.last().time()).reversed())
                .toList();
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
        plays.clear();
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
