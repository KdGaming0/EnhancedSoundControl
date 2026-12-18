package com.github.kdgaming0.enhancedsoundcontrol.island;

import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.google.gson.*;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;

/**
 * The SkyBlock islands the player has been to, by island key ({@code hub}, {@code garden}), with the name
 * Hypixel gave each ("Hub", "Private Island"), so the island selector lists only those. Saved in its own
 * small file, separate from the sound settings. Used on the client thread.
 *
 * <p>File versions: 1 held a list of keys; 2 maps each key to its name.
 */
public final class VisitedIslands {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String VERSION = "version";
    private static final String VISITED = "visited";
    private static final int CURRENT_VERSION = 2;

    /**
     * Known Hypixel SkyBlock island keys (HM API {@code mode} values), always offered in the island selector
     * alongside any additional islands the player has visited or configured overrides for.
     */
    public static final List<String> KNOWN_ISLANDS = List.of(
            "dynamic",
            "hub",
            "garden",
            "farming_1",
            "foraging_1",
            "foraging_2",
            "fishing_1",
            "combat_1",
            "combat_3",
            "crimson_isle",
            "mining_1",
            "mining_2",
            "mining_3",
            "crystal_hollows",
            "mineshaft",
            "winter",
            "dungeon_hub",
            "dungeon",
            "kuudra",
            "rift",
            "dark_auction"
    );

    private final Path file;
    private final SortedMap<String, String> islands = new TreeMap<>();
    private final Map<String, String> nameCache = new HashMap<>();
    private @Nullable Language nameCacheLanguage;
    private int version;
    private boolean writable = true;

    public VisitedIslands(Path file) {
        this.file = file;
    }

    public void load() {
        islands.clear();
        nameCache.clear();
        version++;
        if (Files.notExists(file)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(file)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            JsonElement visited = root.get(VISITED);
            if (visited.isJsonArray()) { // version 1: keys only
                for (JsonElement island : visited.getAsJsonArray()) {
                    put(island.getAsString(), "");
                }
            } else {
                for (Map.Entry<String, JsonElement> island : visited.getAsJsonObject().entrySet()) {
                    put(island.getKey(), island.getValue().getAsString());
                }
            }
        } catch (IOException | JsonParseException | IllegalStateException | ClassCastException
                 | NullPointerException | UnsupportedOperationException e) {
            writable = false;
            EnhancedSoundControl.LOGGER.error("Could not read {}, visited islands will not be saved this session",
                    file, e);
        }
    }

    private void put(String key, String name) {
        String island = IslandTracker.keyOf(key);
        if (island != null) {
            islands.put(island, name.strip());
        }
    }

    public Set<String> islands() {
        return Collections.unmodifiableSet(islands.keySet());
    }

    public int version() {
        return version;
    }

    /**
     * Records a visit. A blank name (Hypixel sent no map) never replaces a name already known.
     */
    public void add(String island, String name) {
        String stripped = name.strip();
        String previous = islands.get(island);
        if (stripped.isEmpty() && previous != null) {
            return;
        }
        islands.put(island, stripped);
        nameCache.remove(island);
        version++;
        if (previous == null) {
            EnhancedSoundControl.LOGGER.info("First visit to SkyBlock island '{}' ({})", island, name);
        }
        if (!stripped.equals(previous)) {
            save();
        }
    }

    /**
     * The island's name: the one Hypixel gave, else a known name from the lang file
     * ({@code enhancedsoundcontrol.island.<key>}, e.g. {@code dynamic} → "Private Island"), else the key in
     * title case. Version 1 files and visits without a map have no name.
     */
    public String name(String island) {
        Language language = Language.getInstance();
        if (language != nameCacheLanguage) {
            nameCacheLanguage = language;
            nameCache.clear();
        }
        String cached = nameCache.get(island);
        if (cached != null) {
            return cached;
        }
        String resolved = resolveName(island, language);
        nameCache.put(island, resolved);
        return resolved;
    }

    private String resolveName(String island, Language language) {
        String name = islands.get(island);
        if (name != null && !name.isEmpty()) {
            return name;
        }
        String key = "enhancedsoundcontrol.island." + island;
        if (language.has(key)) {
            return Component.translatable(key).getString();
        }
        return titleCase(island);
    }

    private static String titleCase(String island) {
        StringBuilder out = new StringBuilder(island.length());
        boolean wordStart = true;
        for (int i = 0; i < island.length(); i++) {
            char c = island.charAt(i);
            if (c == '_') {
                wordStart = true;
            } else {
                if (wordStart && !out.isEmpty()) {
                    out.append(' ');
                }
                out.append(wordStart ? Character.toUpperCase(c) : c);
                wordStart = false;
            }
        }
        return out.toString();
    }

    private void save() {
        if (!writable) {
            return;
        }
        JsonObject root = new JsonObject();
        root.addProperty(VERSION, CURRENT_VERSION);
        JsonObject visited = new JsonObject();
        islands.forEach(visited::addProperty);
        root.add(VISITED, visited);
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, GSON.toJson(root));
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            EnhancedSoundControl.LOGGER.error("Could not save visited islands to {}", file, e);
        }
    }
}
