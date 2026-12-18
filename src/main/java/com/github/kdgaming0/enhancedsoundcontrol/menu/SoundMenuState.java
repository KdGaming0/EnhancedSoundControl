package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundMode;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundScope;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * What the player has chosen in the menu. It lives as long as the screen, so it survives window
 * resizes (which rebuild every widget).
 */
public final class SoundMenuState {

    /**
     * Each view's sort, kept until the game closes, so reopening the menu keeps it. Not saved to disk.
     */
    private static final EnumMap<SoundView, SoundSort> SORTS = new EnumMap<>(SoundView.class);

    private static final List<SoundScope> EVERYWHERE_ONLY = List.of(SoundScope.EVERYWHERE);

    private SoundView view = SoundView.RECENT;
    private String query = "";
    private final EnumSet<SoundSource> categories = EnumSet.noneOf(SoundSource.class);
    private boolean skyBlockMusic;
    private int categoriesVersion;
    private @Nullable Identifier selected;
    private final Set<String> selectedIslands = new LinkedHashSet<>();
    private int selectedIslandsVersion;
    private @Nullable List<SoundScope> cachedEditingScopes;

    public SoundView view() {
        return view;
    }

    public void setView(SoundView view) {
        this.view = view;
    }

    /**
     * How the current view is ordered.
     */
    public SoundSort sort() {
        return SORTS.getOrDefault(view, view.defaultSort());
    }

    public void setSort(SoundSort sort) {
        SORTS.put(view, sort);
    }

    /**
     * The search box text, exactly as typed.
     */
    public String query() {
        return query;
    }

    public void setQuery(String query) {
        this.query = query;
    }

    /**
     * The categories picked in the filter. Empty means every category.
     */
    public Set<SoundSource> categories() {
        return Collections.unmodifiableSet(categories);
    }

    public void toggleCategory(SoundSource category) {
        if (!categories.remove(category)) {
            categories.add(category);
        }
        categoriesVersion++;
    }

    public boolean skyBlockMusic() {
        return skyBlockMusic;
    }

    public void toggleSkyBlockMusic() {
        skyBlockMusic = !skyBlockMusic;
        categoriesVersion++;
    }

    public void setSkyBlockMusic(boolean skyBlockMusic) {
        if (this.skyBlockMusic != skyBlockMusic) {
            this.skyBlockMusic = skyBlockMusic;
            categoriesVersion++;
        }
    }

    public void clearCategories() {
        if (!categories.isEmpty() || skyBlockMusic) {
            categories.clear();
            skyBlockMusic = false;
            categoriesVersion++;
        }
    }

    public int categoriesVersion() {
        return categoriesVersion;
    }

    /**
     * The sound shown in the detail panel, or null when none is selected.
     */
    public @Nullable Identifier selected() {
        return selected;
    }

    /**
     * Selecting a different sound goes back to editing Everywhere, so an island is never edited by accident.
     */
    public void select(@Nullable Identifier sound) {
        if (!Objects.equals(sound, selected)) {
            if (!selectedIslands.isEmpty()) {
                selectedIslands.clear();
                cachedEditingScopes = null;
                selectedIslandsVersion++;
            }
        }
        this.selected = sound;
    }

    /**
     * The islands picked in the Editing selector (SkyBlock only). Empty means editing Everywhere.
     */
    public Set<String> selectedIslands() {
        return Collections.unmodifiableSet(selectedIslands);
    }

    public boolean isEditingEverywhere() {
        return selectedIslands.isEmpty();
    }

    public void toggleIsland(String island) {
        if (!selectedIslands.remove(island)) {
            selectedIslands.add(island);
        }
        cachedEditingScopes = null;
        selectedIslandsVersion++;
    }

    public void clearSelectedIslands() {
        if (!selectedIslands.isEmpty()) {
            selectedIslands.clear();
            cachedEditingScopes = null;
            selectedIslandsVersion++;
        }
    }

    public int selectedIslandsVersion() {
        return selectedIslandsVersion;
    }

    /**
     * The scopes the sliders edit: Everywhere when no islands are checked, else each checked island.
     */
    public List<SoundScope> editingScopes() {
        if (selectedIslands.isEmpty()) {
            return EVERYWHERE_ONLY;
        }
        List<SoundScope> cached = cachedEditingScopes;
        if (cached == null) {
            List<SoundScope> scopes = new ArrayList<>(selectedIslands.size());
            for (String island : selectedIslands) {
                scopes.add(SoundScope.ofIsland(island));
            }
            cached = List.copyOf(scopes);
            cachedEditingScopes = cached;
        }
        return cached;
    }

    /**
     * Which list (Normal or Silent) the menu shows and edits: always the active mode, so what you edit is
     * what you hear. Read from the config, which the mode toggle and the settings screen both change.
     */
    public SoundMode mode() {
        return ModConfig.activeMode();
    }
}
