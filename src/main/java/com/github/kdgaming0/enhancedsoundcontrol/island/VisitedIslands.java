package com.github.kdgaming0.enhancedsoundcontrol.island;

import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.google.gson.*;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.stream.Collectors;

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

    private final Path file;
    private final SortedMap<String, String> islands = new TreeMap<>();
    private boolean writable = true;

    public VisitedIslands(Path file) {
        this.file = file;
    }

    public void load() {
        islands.clear();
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

    public void add(String island, String name) {
        String previous = islands.put(island, name.strip());
        if (previous == null) {
            EnhancedSoundControl.LOGGER.info("First visit to SkyBlock island '{}' ({})", island, name);
        }
        if (!name.strip().equals(previous)) {
            save();
        }
    }

    public String name(String island) {
        String name = islands.get(island);
        if (name != null && !name.isEmpty()) {
            return name;
        }
        return Arrays.stream(island.split("_"))
                .filter(word -> !word.isEmpty())
                .map(word -> word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1))
                .collect(Collectors.joining(" "));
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
