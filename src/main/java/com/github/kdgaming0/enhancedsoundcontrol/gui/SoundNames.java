package com.github.kdgaming0.enhancedsoundcontrol.gui;

import com.github.kdgaming0.enhancedsoundcontrol.config.EnhancedSoundControlConfig;
import com.github.kdgaming0.enhancedsoundcontrol.util.Lang;
import com.github.kdgaming0.enhancedsoundcontrol.util.TextUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Presentation helpers for turning raw sound event ids into readable text.
 */
public final class SoundNames {

    /**
     * Category keys are stable internal identifiers, not display text — they are
     * compared with equals() to drive the All-tab filter. Run them through
     * {@link #categoryLabel} before drawing.
     */
    public static final String CATEGORY_ALL = "all";
    public static final List<String> CATEGORIES = List.of(CATEGORY_ALL, "blocks", "entities", "items", "music", "ui", "ambient", "other");
    private static final Map<Identifier, String> DISPLAY_CACHE = new ConcurrentHashMap<>();
    /**
     * Pre-lowered "id\ndisplay name" per sound, so filtering ~2000 ids per
     * keystroke is one contains() on a cached string instead of two
     * toLowerCase allocations per id. '\n' can't occur in a search box query,
     * so a query can never falsely match across the id/name boundary.
     */
    private static final Map<Identifier, String> SEARCH_KEY_CACHE = new ConcurrentHashMap<>();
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
        String pretty = TextUtil.titleCaseWords(tail, "[._]");
        return pretty.isEmpty() ? path : pretty;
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
     * Returns a stable category key, not display text.
     */
    public static String categoryOf(Identifier id) {
        String path = id.getPath();
        if (path.startsWith("block.")) return "blocks";
        if (path.startsWith("entity.")) return "entities";
        if (path.startsWith("item.")) return "items";
        if (path.startsWith("music.") || path.startsWith("music_disc.")) return "music";
        if (path.startsWith("ui.") || path.startsWith("gui.")) return "ui";
        if (path.startsWith("weather.") || path.startsWith("ambient.") || path.startsWith("event.")) return "ambient";
        return "other";
    }

    /**
     * Translated label for a category key from {@link #CATEGORIES}.
     */
    public static String categoryLabel(String categoryKey) {
        return Lang.get("category." + categoryKey);
    }

    /**
     * Lower a raw search-box query once per filter pass; pair with
     * {@link #matchesNormalized}. Blank queries normalize to "" (match all).
     */
    public static String normalizeQuery(@Nullable String query) {
        return query == null || query.isBlank() ? "" : query.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean matchesNormalized(Identifier id, String normalizedQuery) {
        if (normalizedQuery.isEmpty()) return true;
        String key = SEARCH_KEY_CACHE.computeIfAbsent(id, k ->
                (k.toString() + "\n" + displayName(k)).toLowerCase(Locale.ROOT));
        return key.contains(normalizedQuery);
    }

    /**
     * Every registered sound event id, sorted. Cached; the registry is frozen by menu time.
     */
    public static List<Identifier> allSoundIds() {
        if (allSoundIds == null) {
            allSoundIds = BuiltInRegistries.SOUND_EVENT.keySet().stream()
                    .sorted(Comparator.comparing(Identifier::getNamespace)
                            .thenComparing(Identifier::getPath))
                    .toList();
        }
        return allSoundIds;
    }

    public static String timeAgo(long playedAtMillis) {
        long seconds = Math.max(0, (System.currentTimeMillis() - playedAtMillis) / 1000);
        if (seconds < 5) return Lang.get("time.now");
        if (seconds < 60) return Lang.get("time.seconds", seconds);
        long minutes = seconds / 60;
        if (minutes < 60) return Lang.get("time.minutes", minutes);
        long hours = minutes / 60;
        return hours < 24 ? Lang.get("time.hours", hours) : Lang.get("time.days", hours / 24);
    }
}
