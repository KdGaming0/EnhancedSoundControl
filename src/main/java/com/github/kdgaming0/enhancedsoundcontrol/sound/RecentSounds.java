package com.github.kdgaming0.enhancedsoundcontrol.sound;

import com.github.kdgaming0.enhancedsoundcontrol.config.EnhancedSoundControlConfig;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Recently played sound events, newest first. Recording happens on whatever
 * thread starts the sound, so access is synchronized; the UI reads snapshots.
 */
public final class RecentSounds {

    /**
     * Access-ordered so a re-played sound moves to the tail in O(1); the head
     * is always the least recently played entry, which keeps eviction O(1) too.
     */
    private static final LinkedHashMap<Identifier, Entry> ENTRIES = new LinkedHashMap<>(64, 0.75F, true);
    private static boolean paused;
    private static int revision;

    private RecentSounds() {
    }

    /**
     * Called by the sound listener for every sound event that starts playing.
     */
    public static void record(Identifier id, SoundSource source) {
        synchronized (ENTRIES) {
            Entry existing = ENTRIES.get(id);
            if (existing != null) {
                existing.lastPlayedMillis = System.currentTimeMillis();
                existing.playCount++;
            } else {
                ENTRIES.put(id, new Entry(id, source));
            }
            int max = Math.max(1, EnhancedSoundControlConfig.recentListSize);
            if (ENTRIES.size() > max) {
                Iterator<Entry> eldestFirst = ENTRIES.values().iterator();
                while (ENTRIES.size() > max) {
                    eldestFirst.next();
                    eldestFirst.remove();
                }
            }
            revision++;
        }
    }

    /**
     * Snapshot, most recent first.
     */
    public static List<Entry> snapshot() {
        synchronized (ENTRIES) {
            List<Entry> entries = new ArrayList<>(ENTRIES.values());
            Collections.reverse(entries);
            return entries;
        }
    }

    /**
     * Pausing only freezes the UI; recording keeps going in the background.
     */
    public static boolean isPaused() {
        return paused;
    }

    public static void setPaused(boolean value) {
        paused = value;
    }

    public static int revision() {
        return revision;
    }

    public static final class Entry {
        private final Identifier id;
        private final SoundSource source;
        private long lastPlayedMillis;
        private int playCount;

        private Entry(Identifier id, SoundSource source) {
            this.id = id;
            this.source = source;
            this.lastPlayedMillis = System.currentTimeMillis();
            this.playCount = 1;
        }

        public Identifier id() {
            return id;
        }

        public SoundSource source() {
            return source;
        }

        public long lastPlayedMillis() {
            return lastPlayedMillis;
        }

        public int playCount() {
            return playCount;
        }
    }
}
