package com.github.kdgaming0.enhancedsoundcontrol.settings;

import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Reads and writes the tweaks file, including schema migration.
 */
public final class SoundSettingsJson {

    public static final int CURRENT_VERSION = 1;

    /** Index {@code n} upgrades a file from version {@code n + 1} to {@code n + 2}. */
    private static final List<UnaryOperator<JsonObject>> MIGRATIONS = List.of();

    static {
        if (MIGRATIONS.size() != CURRENT_VERSION - 1) {
            throw new IllegalStateException("CURRENT_VERSION is " + CURRENT_VERSION + " but there are "
                    + MIGRATIONS.size() + " migrations; expected " + (CURRENT_VERSION - 1));
        }
    }

    private static final String VERSION = "schemaVersion";
    private static final String PROFILES = "profiles";
    private static final String SOUNDS = "sounds";
    private static final String EVERYWHERE = "everywhere";
    private static final String ISLANDS = "islands";
    private static final String VOLUME = "volume";
    private static final String FREQUENCY = "frequency";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final DateTimeFormatter BACKUP_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    /**
     * @param writable false when saving would destroy data this build cannot represent or could not read
     */
    public record Loaded(SoundSettings settings, boolean writable) {
    }

    private SoundSettingsJson() {
    }

    public static Loaded load(Path file) {
        if (Files.notExists(file)) {
            return new Loaded(SoundSettings.EMPTY, true);
        }

        JsonObject root;
        try (Reader reader = Files.newBufferedReader(file)) {
            root = JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            EnhancedSoundControl.LOGGER.error("Could not read {}, sound settings will not be saved this session", file, e);
            return new Loaded(SoundSettings.EMPTY, false);
        } catch (JsonParseException | IllegalStateException e) {
            EnhancedSoundControl.LOGGER.error("{} is not valid JSON, starting with empty sound settings", file, e);
            return moveAsideAndStartEmpty(file, "corrupt-" + LocalDateTime.now().format(BACKUP_TIME));
        }

        if (!root.has(VERSION)) {
            EnhancedSoundControl.LOGGER.warn("{} is from an older version of the mod and cannot be read", file);
            return moveAsideAndStartEmpty(file, "legacy-" + LocalDateTime.now().format(BACKUP_TIME));
        }

        int version = readVersion(root);
        if (version < 1) {
            EnhancedSoundControl.LOGGER.error("{} has an invalid {}, starting with empty sound settings", file, VERSION);
            return moveAsideAndStartEmpty(file, "corrupt-" + LocalDateTime.now().format(BACKUP_TIME));
        }
        if (version > CURRENT_VERSION) {
            EnhancedSoundControl.LOGGER.warn("{} was written by a newer version of the mod (schema {}), "
                    + "loading what is understood and not saving changes this session", file, version);
            return new Loaded(decode(root), false);
        }

        for (; version < CURRENT_VERSION; version++) {
            root = MIGRATIONS.get(version - 1).apply(root);
        }
        return new Loaded(decode(root), true);
    }

    /** Writes to a temporary file first, so a crash mid-save leaves the previous file intact. */
    public static void save(Path file, SoundSettings settings) throws IOException {
        Files.createDirectories(file.getParent());
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temp, GSON.toJson(encode(settings)));
        try {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static Loaded moveAsideAndStartEmpty(Path file, String suffix) {
        Path backup = file.resolveSibling(file.getFileName() + "." + suffix);
        try {
            Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
            EnhancedSoundControl.LOGGER.warn("Moved the unreadable file to {}", backup);
            return new Loaded(SoundSettings.EMPTY, true);
        } catch (IOException e) {
            EnhancedSoundControl.LOGGER.error("Could not move {} aside, sound settings will not be saved this session", file, e);
            return new Loaded(SoundSettings.EMPTY, false);
        }
    }

    private static int readVersion(JsonObject root) {
        JsonElement element = root.get(VERSION);
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            return -1;
        }
        return element.getAsInt();
    }

    private static SoundSettings decode(JsonObject root) {
        SoundSettings settings = SoundSettings.EMPTY;
        JsonObject profiles = objectOrNull(root, PROFILES);
        if (profiles == null) {
            return settings;
        }
        for (SoundMode mode : SoundMode.values()) {
            JsonObject profile = objectOrNull(profiles, mode.id());
            JsonObject sounds = profile == null ? null : objectOrNull(profile, SOUNDS);
            if (sounds != null) {
                settings = settings.withProfile(mode, decodeProfile(mode, sounds));
            }
        }
        return settings;
    }

    private static SoundProfile decodeProfile(SoundMode mode, JsonObject sounds) {
        Map<Identifier, SoundEntry> entries = new HashMap<>();
        for (Map.Entry<String, JsonElement> json : sounds.entrySet()) {
            Identifier sound = Identifier.tryParse(json.getKey());
            if (sound == null) {
                EnhancedSoundControl.LOGGER.warn("Skipping sound setting with invalid id '{}'", json.getKey());
                continue;
            }
            try {
                SoundEntry entry = decodeEntry(json.getValue(), mode.baseline()).normalized(mode.baseline());
                if (!entry.isEmpty()) {
                    entries.put(sound, entry);
                }
            } catch (JsonParseException | IllegalArgumentException e) {
                EnhancedSoundControl.LOGGER.warn("Skipping invalid {} setting for {}: {}", mode.id(), sound, e.getMessage());
            }
        }
        return new SoundProfile(entries);
    }

    private static SoundEntry decodeEntry(JsonElement element, SoundTweak defaults) {
        JsonObject json = requireObject(element, "sound setting");
        SoundEntry entry = SoundEntry.EMPTY;

        JsonElement everywhere = json.get(EVERYWHERE);
        if (everywhere != null && !everywhere.isJsonNull()) {
            entry = entry.with(SoundScope.EVERYWHERE, decodeTweak(everywhere, defaults));
        }

        JsonElement islands = json.get(ISLANDS);
        if (islands != null && !islands.isJsonNull()) {
            for (Map.Entry<String, JsonElement> island : requireObject(islands, ISLANDS).entrySet()) {
                entry = entry.with(SoundScope.ofIsland(island.getKey()), decodeTweak(island.getValue(), defaults));
            }
        }
        return entry;
    }

    private static SoundTweak decodeTweak(JsonElement element, SoundTweak defaults) {
        JsonObject json = requireObject(element, "volume/frequency value");
        return new SoundTweak(intField(json, VOLUME, defaults.volume()), intField(json, FREQUENCY, defaults.frequency()));
    }

    private static int intField(JsonObject json, String key, int fallback) {
        JsonElement element = json.get(key);
        if (element == null || element.isJsonNull()) {
            return fallback;
        }
        if (!element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            throw new JsonParseException(key + " is not a number");
        }
        return Math.clamp(Math.round(element.getAsDouble()), Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    private static JsonObject objectOrNull(JsonObject parent, String key) {
        JsonElement element = parent.get(key);
        return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
    }

    private static JsonObject requireObject(JsonElement element, String what) {
        if (!element.isJsonObject()) {
            throw new JsonParseException(what + " is not an object");
        }
        return element.getAsJsonObject();
    }

    private static JsonObject encode(SoundSettings settings) {
        JsonObject root = new JsonObject();
        root.addProperty(VERSION, CURRENT_VERSION);

        JsonObject profiles = new JsonObject();
        for (SoundMode mode : SoundMode.values()) {
            JsonObject sounds = new JsonObject();
            settings.profile(mode).sounds().entrySet().stream()
                    .sorted(Comparator.comparing(entry -> entry.getKey().toString()))
                    .forEach(entry -> sounds.add(entry.getKey().toString(), encodeEntry(entry.getValue())));

            JsonObject profile = new JsonObject();
            profile.add(SOUNDS, sounds);
            profiles.add(mode.id(), profile);
        }
        root.add(PROFILES, profiles);
        return root;
    }

    private static JsonObject encodeEntry(SoundEntry entry) {
        JsonObject json = new JsonObject();
        if (entry.everywhere() != null) {
            json.add(EVERYWHERE, encodeTweak(entry.everywhere()));
        }
        if (!entry.islands().isEmpty()) {
            JsonObject islands = new JsonObject();
            entry.islands().entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(island -> islands.add(island.getKey(), encodeTweak(island.getValue())));
            json.add(ISLANDS, islands);
        }
        return json;
    }

    private static JsonObject encodeTweak(SoundTweak tweak) {
        JsonObject json = new JsonObject();
        json.addProperty(VOLUME, tweak.volume());
        json.addProperty(FREQUENCY, tweak.frequency());
        return json;
    }
}
