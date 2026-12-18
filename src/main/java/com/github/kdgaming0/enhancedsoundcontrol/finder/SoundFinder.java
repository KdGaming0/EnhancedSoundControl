package com.github.kdgaming0.enhancedsoundcontrol.finder;

import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig;
import com.github.kdgaming0.enhancedsoundcontrol.heard.HeardSound;
import com.github.kdgaming0.enhancedsoundcontrol.heard.PlayLog;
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
     * One marker, reused across frames to avoid per-frame allocations while Show in World is active.
     */
    public static final class Marker {
        private Vec3 position;
        private float fade;

        private Marker(Vec3 position, float fade) {
            this.position = position;
            this.fade = fade;
        }

        private void set(Vec3 position, float fade) {
            this.position = position;
            this.fade = fade;
        }

        public Vec3 position() {
            return position;
        }

        public float fade() {
            return fade;
        }
    }

    private final PlayLog log;
    private final List<Marker> markerPool = new ArrayList<>();
    private final List<Marker> activeMarkers = new ArrayList<>();
    private final PlayLog.SpotConsumer spotCollector = this::collectSpot;
    private long collectNow;

    private @Nullable Identifier sound;
    private Component name = Component.empty();
    private long startedAt;
    private long durationMs;
    /**
     * The sound's last position before the start, shown until it plays again; null when it had none here.
     */
    private @Nullable Vec3 lastBefore;

    public SoundFinder(PlayLog log) {
        this.log = log;
    }

    /**
     * Fast check with no clock call: true only while a target sound is set.
     */
    public boolean hasTarget() {
        return sound != null;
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
        this.lastBefore = log.latestPosition(sound);
    }

    public void stop() {
        sound = null;
        lastBefore = null;
        activeMarkers.clear();
        markerPool.clear();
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
     * Reuses an internal buffer; callers must not retain the returned list or its elements across frames.
     */
    public List<Marker> markers(long now) {
        activeMarkers.clear();
        Identifier target = this.sound;
        if (target == null) {
            return activeMarkers;
        }
        collectNow = now;
        log.forEachSpotSince(target, Math.max(startedAt, now - MARKER_MS), spotCollector);
        if (activeMarkers.isEmpty() && lastBefore != null && !log.hasPlayedSince(target, startedAt)) {
            addMarker(lastBefore, 1.0F);
        }
        return activeMarkers;
    }

    private void collectSpot(Vec3 position, long time) {
        if (!nearAny(activeMarkers, position)) {
            addMarker(position, 1.0F - (float) (collectNow - time) / MARKER_MS);
        }
    }

    private void addMarker(Vec3 position, float fade) {
        int index = activeMarkers.size();
        Marker marker;
        if (index < markerPool.size()) {
            marker = markerPool.get(index);
            marker.set(position, fade);
        } else {
            marker = new Marker(position, fade);
            markerPool.add(marker);
        }
        activeMarkers.add(marker);
    }

    private static boolean nearAny(List<Marker> markers, Vec3 position) {
        for (Marker marker : markers) {
            if (marker.position.distanceToSqr(position) < SAME_SPOT_SQR) {
                return true;
            }
        }
        return false;
    }
}
