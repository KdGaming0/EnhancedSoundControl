package com.github.kdgaming0.enhancedsoundcontrol.heard;

import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Everything heard of one sound this session: how often, the latest play, and every category it came in.
 */
public final class HeardSound {

    private final Identifier id;
    private final EnumSet<SoundSource> categories = EnumSet.noneOf(SoundSource.class);
    private Set<SoundSource> unmodifiableCategories;
    private int count;
    private SoundPlay last;

    HeardSound(Identifier id) {
        this.id = id;
    }

    public Identifier id() {
        return id;
    }

    void add(SoundPlay play) {
        count++;
        last = play;
        categories.add(play.category());
    }

    public int count() {
        return count;
    }

    public SoundPlay last() {
        return last;
    }

    /**
     * Every category this sound has been played in.
     */
    public Set<SoundSource> categories() {
        if (unmodifiableCategories == null) {
            unmodifiableCategories = Collections.unmodifiableSet(categories);
        }
        return unmodifiableCategories;
    }
}
