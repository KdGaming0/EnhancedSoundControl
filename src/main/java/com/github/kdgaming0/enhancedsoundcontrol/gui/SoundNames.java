package com.github.kdgaming0.enhancedsoundcontrol.gui;

import com.github.kdgaming0.enhancedsoundcontrol.config.EnhancedSoundControlConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Presentation helpers for turning raw sound event ids into readable text.
 */
public final class SoundNames {

    public static final String CATEGORY_ALL = "All";
    public static final List<String> CATEGORIES = List.of(CATEGORY_ALL, "Blocks", "Entities", "Items", "Music", "UI", "Ambient", "Other");
    private static final Map<Identifier, String> DISPLAY_CACHE = new ConcurrentHashMap<>();
    private static List<Identifier> allSoundIds;

    private SoundNames() {
    }

    /**
     * Prefers the vanilla subtitle ("Creeper hisses"); falls back to a prettified path. Render thread only.
     */
    public static String displayName(Identifier id) {
        return DISPLAY_CACHE.computeIfAbsent(id, SoundNames::computeDisplayName);
    }

    private static String computeDisplayName(Identifier id) {
        try {
            WeighedSoundEvents event = Minecraft.getInstance().getSoundManager().getSoundEvent(id);
            Component subtitle = event == null ? null : event.getSubtitle();
            if (subtitle != null && !subtitle.getString().isBlank()) {
                return subtitle.getString();
            }
        } catch (Exception ignored) {
            // Sound system not ready yet; fall through to the prettified path.
        }
        String path = id.getPath();
        String tail = path.contains(".") ? path.substring(path.indexOf('.') + 1) : path;
        StringBuilder sb = new StringBuilder();
        for (String word : tail.split("[._]")) {
            if (word.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return !sb.isEmpty() ? sb.toString() : path;
    }

    /**
     * Id text for display, honoring the "strip minecraft:" setting.
     */
    public static String idForDisplay(Identifier id) {
        if (EnhancedSoundControlConfig.stripMinecraftNamespace && "minecraft".equals(id.getNamespace())) {
            return id.getPath();
        }
        return id.toString();
    }

    /**
     * Path-based heuristic; sound events carry no SoundSource until play time.
     */
    public static String categoryOf(Identifier id) {
        String path = id.getPath();
        if (path.startsWith("block.")) return "Blocks";
        if (path.startsWith("entity.")) return "Entities";
        if (path.startsWith("item.")) return "Items";
        if (path.startsWith("music.") || path.startsWith("music_disc.")) return "Music";
        if (path.startsWith("ui.") || path.startsWith("gui.")) return "UI";
        if (path.startsWith("weather.") || path.startsWith("ambient.") || path.startsWith("event.")) return "Ambient";
        return "Other";
    }

    public static boolean matchesQuery(Identifier id, String query) {
        if (query == null || query.isBlank()) return true;
        String q = query.toLowerCase(Locale.ROOT);
        return id.toString().contains(q) || displayName(id).toLowerCase(Locale.ROOT).contains(q);
    }

    /**
     * Every registered sound event id, sorted. Cached; the registry is frozen by menu time.
     */
    public static List<Identifier> allSoundIds() {
        if (allSoundIds == null) {
            allSoundIds = BuiltInRegistries.SOUND_EVENT.keySet().stream()
                    .sorted(Comparator.comparing(Identifier::toString))
                    .toList();
        }
        return allSoundIds;
    }

    public static String timeAgo(long playedAtMillis) {
        long seconds = Math.max(0, (System.currentTimeMillis() - playedAtMillis) / 1000);
        if (seconds < 5) return "now";
        if (seconds < 60) return seconds + "s";
        long minutes = seconds / 60;
        if (minutes < 60) return minutes + "m";
        long hours = minutes / 60;
        return hours < 24 ? hours + "h" : (hours / 24) + "d";
    }
}
