package com.github.kdgaming0.enhancedsoundcontrol.finder;

import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig;
import com.github.kdgaming0.enhancedsoundcontrol.heard.HeardSound;
import com.github.kdgaming0.enhancedsoundcontrol.heard.PlayLog;
import com.github.kdgaming0.enhancedsoundcontrol.heard.SoundPlay;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Show in world: for {@link ModConfig#showInWorldDuration} seconds after it starts, every play of one sound
 * becomes a marker where it played. Reads the {@link PlayLog} and keeps no plays of its own. Used on the
 * client thread.
 *
 * <p>Each marker lasts {@value #MARKER_MS} ms after its play, so a sound that plays constantly
 * (footsteps) doesn't flood the screen. The sound's last play before the start is shown too, until the
 * first new play, so even a rare sound has a marker straight away.
 */
public final class SoundFinder {

    public static final long MARKER_MS = 5_000;
    private static final double SAME_SPOT_SQR = 1.0;

    /**
     * One marker.
     *
     * @param fade 1 when the sound just played, falling to 0 when the marker goes
     */
    public record Marker(Vec3 position, float fade) {
    }

    private final PlayLog log;
    private @Nullable Identifier sound;
    private Component name = Component.empty();
    private long startedAt;
    private long durationMs;
    /**
     * The sound's last play before the start, shown until it plays again; null when it had none here.
     */
    private @Nullable SoundPlay lastBefore;

    public SoundFinder(PlayLog log) {
        this.log = log;
    }

    /**
     * Whether a sound can be shown: only ones whose last play had a position in this world (not music or UI).
     */
    public boolean canShow(@Nullable HeardSound heard) {
        return heard != null && log.isHere(heard.last());
    }

    /**
     * Starts showing {@code sound}, replacing whatever was shown. A new world stops it.
     */
    public void start(Identifier sound, Component name, long now) {
        this.sound = sound;
        this.name = name;
        this.startedAt = now;
        this.durationMs = ModConfig.showInWorldDuration * 1000L;
        SoundPlay last = log.latestPlay(sound);
        this.lastBefore = last != null && log.isHere(last) ? last : null;
    }

    public void stop() {
        sound = null;
        lastBefore = null;
    }

    /**
     * Whether a sound is being shown at {@code now}; stops the finder once its time is up.
     */
    public boolean isActive(long now) {
        if (sound != null && now - startedAt >= durationMs) {
            stop();
        }
        return sound != null;
    }

    public Component name() {
        return name;
    }

    public long remainingMs(long now) {
        return Math.max(0, durationMs - (now - startedAt));
    }

    /**
     * The markers to draw at {@code now}, newest first. Only call while {@link #isActive}.
     */
    public List<Marker> markers(long now) {
        List<Marker> markers = new ArrayList<>();
        log.forEachPlaySince(Math.max(startedAt, now - MARKER_MS), play -> {
            if (play.id().equals(sound) && log.isHere(play) && !nearAny(markers, play.position())) {
                markers.add(new Marker(play.position(), 1.0F - (float) (now - play.time()) / MARKER_MS));
            }
        });
        if (lastBefore != null && !playedSinceStart()) {
            markers.add(new Marker(lastBefore.position(), 1.0F));
        }
        return markers;
    }

    private boolean playedSinceStart() {
        boolean[] played = {false};
        log.forEachPlaySince(startedAt, play -> played[0] |= play.id().equals(sound));
        return played[0];
    }

    private static boolean nearAny(List<Marker> markers, Vec3 position) {
        for (Marker marker : markers) {
            if (marker.position().distanceToSqr(position) < SAME_SPOT_SQR) {
                return true;
            }
        }
        return false;
    }
}
