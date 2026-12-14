package com.github.kdgaming0.enhancedsoundcontrol.island;

import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundScope;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

//? if fabric {
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.azureaaron.hmapi.events.HypixelPacketEvents;
import net.azureaaron.hmapi.network.HypixelNetworking;
import net.azureaaron.hmapi.network.packet.s2c.HypixelS2CPacket;
import net.azureaaron.hmapi.network.packet.v1.s2c.LocationUpdateS2CPacket;
import java.util.Map;
//?}

/**
 * Which SkyBlock island the player is on, from the Hypixel Mod API's location updates (sent on every
 * server switch). The island key is the location's mode, e.g. {@code hub}, {@code garden} or
 * {@code dynamic} for a Private Island. Off SkyBlock, or off Hypixel, there is no island. Each island
 * seen is added to {@link VisitedIslands}. Updates arrive on the client thread.
 *
 * <p>HM API is Fabric-only, so on NeoForge nothing subscribes and there is never an island
 * ({@link com.github.kdgaming0.enhancedsoundcontrol.Platform#SKYBLOCK}).
 */
public final class IslandTracker {

    private static final String SKYBLOCK = "SKYBLOCK";

    private final VisitedIslands visited;
    private @Nullable SoundScope current;

    public IslandTracker(VisitedIslands visited) {
        this.visited = visited;
    }

    public void register() {
        //? if fabric {
        HypixelNetworking.registerToEvents(new Object2IntOpenHashMap<>(Map.of(LocationUpdateS2CPacket.ID, 1)));
        HypixelPacketEvents.LOCATION_UPDATE.register(this::onLocation);
        //?}
    }

    public void onDisconnect() {
        current = null;
    }

    //? if fabric {
    private void onLocation(HypixelS2CPacket packet) {
        if (packet instanceof LocationUpdateS2CPacket location) {
            onLocation(location.serverType(), location.mode(), location.map());
        }
    }
    //?}

    private void onLocation(Optional<String> serverType, Optional<String> mode, Optional<String> map) {
        String island = islandOf(serverType, mode);
        current = island != null ? SoundScope.ofIsland(island) : null;
        if (island != null) {
            visited.add(island, map.orElse(""));
        }
    }

    private static @Nullable String islandOf(Optional<String> serverType, Optional<String> mode) {
        if (serverType.filter(SKYBLOCK::equalsIgnoreCase).isEmpty()) {
            return null;
        }
        return mode.map(IslandTracker::keyOf).orElse(null);
    }

    static @Nullable String keyOf(String mode) {
        return mode.isBlank() ? null : SoundScope.ofIsland(mode).island();
    }

    public boolean onSkyBlock() {
        return current != null;
    }

    public @Nullable SoundScope currentIsland() {
        return current;
    }
}
