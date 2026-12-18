package com.github.kdgaming0.enhancedsoundcontrol.catalog;

import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.MobCategory;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Function;

/**
 * Every sound the game knows (vanilla, modded and resource-pack), as display-ready {@link CatalogEntry}s,
 * so the list, search and filters never touch Minecraft's sound classes. Build it on the client thread
 * each time the menu opens; it is a snapshot and does not change afterwards.
 */
public final class SoundCatalog {

    /**
     * The list order: by name (ignoring case), then id.
     */
    public static final Comparator<CatalogEntry> ORDER =
            Comparator.comparing(CatalogEntry::plainName, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(CatalogEntry::id);

    private static final Set<SoundSource>[] SINGLE_CATEGORY = singleCategorySets();
    private static final Map<Identifier, SoundSource> GUESSED_CATEGORIES = new HashMap<>();

    @SuppressWarnings("unchecked")
    private static Set<SoundSource>[] singleCategorySets() {
        SoundSource[] values = SoundSource.values();
        Set<SoundSource>[] sets = new Set[values.length];
        for (int i = 0; i < values.length; i++) {
            sets[i] = Set.of(values[i]);
        }
        return sets;
    }

    private static Set<SoundSource> singletonCategory(SoundSource source) {
        return SINGLE_CATEGORY[source.ordinal()];
    }

    private final List<CatalogEntry> entries;
    private final Map<Identifier, CatalogEntry> byId;

    private SoundCatalog(List<CatalogEntry> entries) {
        this.entries = entries;
        this.byId = HashMap.newHashMap(entries.size());
        for (CatalogEntry entry : entries) {
            byId.put(entry.id(), entry);
        }
    }

    /**
     * @param heardCategories the categories each sound has been heard in this session (empty if not
     *                        heard); these replace the guess from its id
     */
    public static SoundCatalog build(SoundManager soundManager, Function<Identifier, Set<SoundSource>> heardCategories) {
        Collection<Identifier> available = soundManager.getAvailableSounds();
        List<CatalogEntry> entries = new ArrayList<>(available.size());
        for (Identifier id : available) {
            entries.add(new CatalogEntry(id, nameOf(soundManager.getSoundEvent(id), id),
                    categoriesOf(id, heardCategories.apply(id))));
        }
        entries.sort(ORDER);
        return new SoundCatalog(List.copyOf(entries));
    }

    /**
     * All entries, sorted by name, then id.
     */
    public List<CatalogEntry> entries() {
        return entries;
    }

    /**
     * The entry for a sound id, or null when the game doesn't know that sound.
     */
    public @Nullable CatalogEntry get(Identifier id) {
        return byId.get(id);
    }

    /**
     * The entry for a sound id, or a stand-in named by its id when the game doesn't know the sound
     * (e.g. a setting left over from a removed mod or resource pack).
     */
    public CatalogEntry entryFor(Identifier id) {
        CatalogEntry entry = byId.get(id);
        return entry != null ? entry : new CatalogEntry(id, Component.literal(SoundIds.display(id)),
                singletonCategory(guessCategory(id)));
    }

    public int size() {
        return entries.size();
    }

    private static Component nameOf(WeighedSoundEvents event, Identifier id) {
        Component subtitle = event != null ? event.getSubtitle() : null;
        return subtitle != null ? subtitle : Component.literal(SoundIds.display(id));
    }

    private static Set<SoundSource> categoriesOf(Identifier id, Set<SoundSource> heard) {
        if (heard.isEmpty()) {
            return singletonCategory(guessCategory(id));
        }
        if (heard.size() == 1) {
            return singletonCategory(heard.iterator().next());
        }
        return Set.copyOf(heard);
    }

    /**
     * Minecraft has no fixed category per sound: whoever plays it picks one. This guesses from the id
     * for sounds that haven't been heard yet; once heard, the real category replaces the guess.
     */
    static SoundSource guessCategory(Identifier id) {
        SoundSource cached = GUESSED_CATEGORIES.get(id);
        if (cached != null) {
            return cached;
        }
        SoundSource guessed = computeGuessedCategory(id);
        GUESSED_CATEGORIES.put(id, guessed);
        return guessed;
    }

    private static SoundSource computeGuessedCategory(Identifier id) {
        String path = id.getPath();
        if (path.startsWith("block.")) return SoundSource.BLOCKS;
        if (path.startsWith("music_disc.")) return SoundSource.RECORDS;
        if (path.startsWith("music.")) return SoundSource.MUSIC;
        if (path.startsWith("weather.")) return SoundSource.WEATHER;
        if (path.startsWith("ambient.")) return SoundSource.AMBIENT;
        if (path.startsWith("ui.")) return SoundSource.UI;
        if (path.startsWith("entity.")) return guessEntityCategory(id);
        return SoundSource.MASTER;
    }

    private static SoundSource guessEntityCategory(Identifier id) {
        String path = id.getPath();
        int typeEnd = path.indexOf('.', "entity.".length());
        if (typeEnd < 0) return SoundSource.NEUTRAL;
        String type = path.substring("entity.".length(), typeEnd);
        if (type.equals("player")) return SoundSource.PLAYERS;

        Identifier typeId = Identifier.tryBuild(id.getNamespace(), type);
        boolean monster = typeId != null && BuiltInRegistries.ENTITY_TYPE.getOptional(typeId)
                .map(entityType -> entityType.getCategory() == MobCategory.MONSTER)
                .orElse(false);
        return monster ? SoundSource.HOSTILE : SoundSource.NEUTRAL;
    }
}
