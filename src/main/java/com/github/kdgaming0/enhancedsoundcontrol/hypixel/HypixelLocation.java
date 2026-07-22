package com.github.kdgaming0.enhancedsoundcontrol.hypixel;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.azureaaron.hmapi.events.HypixelPacketEvents;
import net.azureaaron.hmapi.network.HypixelNetworking;
import net.azureaaron.hmapi.network.packet.s2c.ErrorS2CPacket;
import net.azureaaron.hmapi.network.packet.s2c.HypixelS2CPacket;
import net.azureaaron.hmapi.network.packet.v1.s2c.LocationUpdateS2CPacket;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * Tracks the player's current SkyBlock island via Hypixel's Mod API
 * (hyevent:location, delivered by HM API). Location packets arrive on the
 * network thread, so the state is volatile; readers (the playback mixin and
 * the GUI) only ever see a consistent mode string or null.
 */
public final class HypixelLocation {

    private static volatile @Nullable String skyBlockMode;

    private HypixelLocation() {
    }

    public static void init() {
        // HM API sends the registration packet itself upon joining Hypixel.
        HypixelNetworking.registerToEvents(Util.make(new Object2IntOpenHashMap<>(),
                map -> map.put(LocationUpdateS2CPacket.ID, 1)));

        HypixelPacketEvents.LOCATION_UPDATE.register(HypixelLocation::handlePacket);

        // Leaving the server (or Hypixel crashing us to a lobby-less limbo) must clear the island.
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> skyBlockMode = null);
    }

    private static void handlePacket(HypixelS2CPacket packet) {
        switch (packet) {
            case LocationUpdateS2CPacket(
                    String serverName, Optional<String> serverType,
                    Optional<String> lobbyName, Optional<String> mode,
                    Optional<String> map
            ) -> {
                if (serverType.isPresent() && "SKYBLOCK".equals(serverType.get()) && mode.isPresent()) {
                    skyBlockMode = mode.get();
                    map.ifPresent(name -> SkyBlockIslands.learn(mode.get(), name));
                } else {
                    // Lobby, another gamemode, or limbo: island tweaks must not apply.
                    skyBlockMode = null;
                }
            }
            case ErrorS2CPacket(var id, var error) -> skyBlockMode = null;
            default -> {
                // Future packet versions may fire this same event; ignore them.
            }
        }
    }

    /**
     * The current SkyBlock mode key (e.g. "mining_3"), or null when not on SkyBlock.
     */
    public static @Nullable String currentMode() {
        return skyBlockMode;
    }

    public static boolean isOnSkyBlock() {
        return skyBlockMode != null;
    }
}