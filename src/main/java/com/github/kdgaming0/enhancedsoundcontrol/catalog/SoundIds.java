package com.github.kdgaming0.enhancedsoundcontrol.catalog;

import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig;
import net.minecraft.resources.Identifier;

/**
 * How sound ids are shown: without the {@code minecraft:} prefix when Hide minecraft: is on, so
 * vanilla sounds read {@code entity.cow.ambient}. Only for display; copying and searching use the full id.
 */
public final class SoundIds {

    public static final String SKYBLOCK_NAMESPACE = "hypixel_skyblock";
    private static final String MUSIC_PREFIX = "music.";

    private SoundIds() {
    }

    public static String display(Identifier id) {
        return ModConfig.hideMinecraftNamespace && id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)
                ? id.getPath()
                : id.toString();
    }

    /**
     * Whether {@code id} is one of Hypixel SkyBlock's server resource-pack music tracks.
     */
    public static boolean isSkyBlockMusic(Identifier id) {
        return SKYBLOCK_NAMESPACE.equals(id.getNamespace()) && id.getPath().startsWith(MUSIC_PREFIX);
    }
}
