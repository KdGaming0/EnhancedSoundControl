package com.github.kdgaming0.enhancedsoundcontrol.sound;

import com.github.kdgaming0.enhancedsoundcontrol.config.EnhancedSoundControlConfig;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Recently played sound events, newest first. Recording happens on whatever
 * thread starts the sound, so access is synchronized; the UI reads snapshots.
 */
public final class RecentSounds {

    private static final Deque<Entry> ENTRIES = new ArrayDeque<>();
    private static boolean paused;
    private static int revision;

    private RecentSounds() {
    }

    /**
     * Called by the sound listener for every sound event that starts playing.
     */
    public static void record(Identifier id, SoundSource source) {
        synchronized (ENTRIES) {
            Entry existing = null;
            for (Entry entry : ENTRIES) {
                if (entry.id.equals(id)) {
                    existing = entry;
                    break;
                }
            }
            if (existing != null) {
                ENTRIES.remove(existing);
                existing.lastPlayedMillis = System.currentTimeMillis();
                existing.playCount++;
                ENTRIES.addFirst(existing);
            } else {
                ENTRIES.addFirst(new Entry(id, source));
            }
            int max = Math.max(1, EnhancedSoundControlConfig.recentListSize);
            while (ENTRIES.size() > max) {
                ENTRIES.removeLast();
            }
            revision++;
        }
    }

    /**
     * Snapshot, most recent first.
     */
    public static List<Entry> snapshot() {
        synchronized (ENTRIES) {
            return new ArrayList<>(ENTRIES);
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
