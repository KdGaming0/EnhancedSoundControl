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
    private Set<SoundSource> categories = Set.of();
    private boolean skyBlockMusic;
    private @Nullable Identifier selected;
    private Set<String> selectedIslands = Set.of();
    private List<SoundScope> editingScopes = EVERYWHERE_ONLY;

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
     * The categories picked in the filter, in vanilla's order. Empty means every category. Never changes: picking
     * another one makes a new set.
     */
    public Set<SoundSource> categories() {
        return categories;
    }

    public void toggleCategory(SoundSource category) {
        Set<SoundSource> changed = EnumSet.noneOf(SoundSource.class);
        changed.addAll(categories);
        if (!changed.remove(category)) {
            changed.add(category);
        }
        categories = Collections.unmodifiableSet(changed);
    }

    public boolean skyBlockMusic() {
        return skyBlockMusic;
    }

    public void toggleSkyBlockMusic() {
        skyBlockMusic = !skyBlockMusic;
    }

    public void clearCategories() {
        categories = Set.of();
        skyBlockMusic = false;
    }

    /**
     * Forgets the choices that are only offered on SkyBlock.
     */
    public void clearSkyBlockChoices() {
        clearSelectedIslands();
        skyBlockMusic = false;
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
            clearSelectedIslands();
        }
        this.selected = sound;
    }

    /**
     * The islands picked in the Editing selector (SkyBlock only), first picked first. Empty means editing Everywhere.
     */
    public Set<String> selectedIslands() {
        return selectedIslands;
    }

    public void toggleIsland(String island) {
        Set<String> changed = new LinkedHashSet<>(selectedIslands);
        if (!changed.remove(island)) {
            changed.add(island);
        }
        setSelectedIslands(changed);
    }

    public void clearSelectedIslands() {
        setSelectedIslands(Set.of());
    }

    private void setSelectedIslands(Set<String> islands) {
        selectedIslands = Collections.unmodifiableSet(islands);
        editingScopes = islands.isEmpty() ? EVERYWHERE_ONLY : islands.stream().map(SoundScope::ofIsland).toList();
    }

    /**
     * The scopes the sliders edit: Everywhere when no islands are checked, else each checked island.
     */
    public List<SoundScope> editingScopes() {
        return editingScopes;
    }

    /**
     * Which list (Normal or Silent) the menu shows and edits: always the active mode, so what you edit is
     * what you hear. Read from the config, which the mode toggle and the settings screen both change.
     */
    public SoundMode mode() {
        return ModConfig.activeMode();
    }
}
