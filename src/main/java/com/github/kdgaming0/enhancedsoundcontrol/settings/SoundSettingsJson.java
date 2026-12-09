package com.github.kdgaming0.enhancedsoundcontrol.settings;

import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.google.gson.*;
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

    /**
     * Index {@code n} upgrades a file from version {@code n + 1} to {@code n + 2}.
     */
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
            EnhancedSoundControl.LOGGER.info("{} is from an earlier release of the mod, converting it", file);
            Skips skips = new Skips();
            SoundSettings settings = decode(fromRelease(root), skips);
            return rewriteKeepingBackup(file, settings, "legacy-" + LocalDateTime.now().format(BACKUP_TIME));
        }

        int version = readVersion(root);
        if (version < 1) {
            EnhancedSoundControl.LOGGER.error("{} has an invalid {}, starting with empty sound settings", file, VERSION);
            return moveAsideAndStartEmpty(file, "corrupt-" + LocalDateTime.now().format(BACKUP_TIME));
        }
        if (version > CURRENT_VERSION) {
            EnhancedSoundControl.LOGGER.warn("{} was written by a newer version of the mod (schema {}), "
                    + "loading what is understood and not saving changes this session", file, version);
            return new Loaded(decode(root, new Skips()), false);
        }

        for (; version < CURRENT_VERSION; version++) {
            root = MIGRATIONS.get(version - 1).apply(root);
        }
        Skips skips = new Skips();
        SoundSettings settings = decode(root, skips);
        if (skips.any) {
            return rewriteKeepingBackup(file, settings, "invalid-" + LocalDateTime.now().format(BACKUP_TIME));
        }
        return new Loaded(settings, true);
    }

    /**
     * Copies the file aside, then writes {@code settings} over it straight away, so the copy is made once
     * and not again at every launch. When the copy fails nothing is saved this session.
     */
    private static Loaded rewriteKeepingBackup(Path file, SoundSettings settings, String suffix) {
        Path backup = file.resolveSibling(file.getFileName() + "." + suffix);
        try {
            Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
            EnhancedSoundControl.LOGGER.warn("Kept the original sound settings file as {}", backup);
        } catch (IOException e) {
            EnhancedSoundControl.LOGGER.error("Could not back up {}, sound settings will not be saved this session", file, e);
            return new Loaded(settings, false);
        }
        try {
            save(file, settings);
        } catch (IOException e) {
            EnhancedSoundControl.LOGGER.error("Could not rewrite {}", file, e);
        }
        return new Loaded(settings, true);
    }

    /**
     * Set while decoding when any part of the file was skipped.
     */
    private static final class Skips {
        private boolean any;

        private void skip(String message, Object... args) {
            any = true;
            EnhancedSoundControl.LOGGER.warn(message, args);
        }
    }

    private static final int RELEASE_DEFAULT = 100;

    /**
     * The release's file in this schema, for {@link #decode}. Island names are dropped: they are re-learned on visit.
     */
    private static JsonObject fromRelease(JsonObject root) {
        JsonObject normal;
        JsonObject silent = null;
        JsonObject profiles = objectOrNull(root, PROFILES);
        if (profiles != null) {
            normal = objectOrNull(profiles, SoundMode.NORMAL.id());
            silent = objectOrNull(profiles, SoundMode.SILENT.id());
        } else if (objectOrNull(root, SOUNDS) != null) {
            normal = objectOrNull(root, SOUNDS);
        } else {
            normal = root;
        }

        JsonObject converted = new JsonObject();
        converted.addProperty(VERSION, CURRENT_VERSION);
        JsonObject newProfiles = new JsonObject();
        newProfiles.add(SoundMode.NORMAL.id(), releaseProfile(normal, profiles != null || normal != root));
        newProfiles.add(SoundMode.SILENT.id(), releaseProfile(silent, true));
        converted.add(PROFILES, newProfiles);
        return converted;
    }

    private static JsonObject releaseProfile(JsonObject sounds, boolean withIslands) {
        JsonObject converted = new JsonObject();
        if (sounds != null) {
            for (Map.Entry<String, JsonElement> sound : sounds.entrySet()) {
                if (!sound.getValue().isJsonObject()) {
                    continue;
                }
                JsonObject old = sound.getValue().getAsJsonObject();
                JsonObject entry = new JsonObject();
                entry.add(EVERYWHERE, releaseTweak(old));
                JsonObject islands = objectOrNull(old, ISLANDS);
                if (withIslands && islands != null) {
                    JsonObject newIslands = new JsonObject();
                    for (Map.Entry<String, JsonElement> island : islands.entrySet()) {
                        newIslands.add(island.getKey(), island.getValue().isJsonObject()
                                ? releaseTweak(island.getValue().getAsJsonObject()) : island.getValue());
                    }
                    entry.add(ISLANDS, newIslands);
                }
                converted.add(sound.getKey(), entry);
            }
        }
        JsonObject profile = new JsonObject();
        profile.add(SOUNDS, converted);
        return profile;
    }

    private static JsonObject releaseTweak(JsonObject old) {
        JsonObject tweak = new JsonObject();
        tweak.add(VOLUME, old.has(VOLUME) ? old.get(VOLUME) : new JsonPrimitive(RELEASE_DEFAULT));
        tweak.add(FREQUENCY, old.has(FREQUENCY) ? old.get(FREQUENCY) : new JsonPrimitive(RELEASE_DEFAULT));
        return tweak;
    }

    /**
     * Writes to a temporary file first, so a crash mid-save leaves the previous file intact.
     */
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

    private static SoundSettings decode(JsonObject root, Skips skips) {
        SoundSettings settings = SoundSettings.EMPTY;
        JsonObject profiles = objectOrNull(root, PROFILES);
        if (profiles == null) {
            return settings;
        }
        for (SoundMode mode : SoundMode.values()) {
            JsonObject profile = objectOrNull(profiles, mode.id());
            JsonObject sounds = profile == null ? null : objectOrNull(profile, SOUNDS);
            if (sounds != null) {
                settings = settings.withProfile(mode, decodeProfile(mode, sounds, skips));
            }
        }
        return settings;
    }

    private static SoundProfile decodeProfile(SoundMode mode, JsonObject sounds, Skips skips) {
        Map<Identifier, SoundEntry> entries = new HashMap<>();
        for (Map.Entry<String, JsonElement> json : sounds.entrySet()) {
            Identifier sound = Identifier.tryParse(json.getKey());
            if (sound == null) {
                skips.skip("Skipping sound setting with invalid id '{}'", json.getKey());
                continue;
            }
            if (!json.getValue().isJsonObject()) {
                skips.skip("Skipping invalid {} setting for {}: not an object", mode.id(), sound);
                continue;
            }
            SoundEntry entry = decodeEntry(mode, sound, json.getValue().getAsJsonObject(), skips)
                    .normalized(mode.baseline());
            if (!entry.isEmpty()) {
                entries.put(sound, entry);
            }
        }
        return new SoundProfile(entries);
    }

    /**
     * Each value is read on its own, so one bad island or Everywhere value doesn't take the rest with it.
     */
    private static SoundEntry decodeEntry(SoundMode mode, Identifier sound, JsonObject json, Skips skips) {
        SoundTweak defaults = mode.baseline();
        SoundEntry entry = SoundEntry.EMPTY;

        JsonElement everywhere = json.get(EVERYWHERE);
        if (everywhere != null && !everywhere.isJsonNull()) {
            try {
                entry = entry.with(SoundScope.EVERYWHERE, decodeTweak(everywhere, defaults));
            } catch (JsonParseException e) {
                skips.skip("Skipping invalid {} Everywhere value for {}: {}", mode.id(), sound, e.getMessage());
            }
        }

        JsonElement islands = json.get(ISLANDS);
        if (islands != null && !islands.isJsonNull()) {
            if (!islands.isJsonObject()) {
                skips.skip("Skipping invalid {} island values for {}: not an object", mode.id(), sound);
                return entry;
            }
            for (Map.Entry<String, JsonElement> island : islands.getAsJsonObject().entrySet()) {
                try {
                    SoundScope scope = SoundScope.ofIsland(island.getKey());
                    if (entry.get(scope) != null) {
                        skips.skip("Skipping {} value for {} on island '{}': that island is already set as '{}'",
                                mode.id(), sound, island.getKey(), scope.island());
                        continue;
                    }
                    entry = entry.with(scope, decodeTweak(island.getValue(), defaults));
                } catch (JsonParseException | IllegalArgumentException e) {
                    skips.skip("Skipping invalid {} value for {} on island '{}': {}",
                            mode.id(), sound, island.getKey(), e.getMessage());
                }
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
