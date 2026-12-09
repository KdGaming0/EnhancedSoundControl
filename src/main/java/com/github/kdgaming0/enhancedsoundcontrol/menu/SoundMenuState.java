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

    private SoundView view = SoundView.RECENT;
    private String query = "";
    private final EnumSet<SoundSource> categories = EnumSet.noneOf(SoundSource.class);
    private @Nullable Identifier selected;
    private SoundScope scope = SoundScope.EVERYWHERE;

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
    }

    public void clearCategories() {
        categories.clear();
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
            scope = SoundScope.EVERYWHERE;
        }
        this.selected = sound;
    }

    /**
     * Where the sliders' edits go: Everywhere, or the island picked in the Editing selector (SkyBlock only).
     */
    public SoundScope scope() {
        return scope;
    }

    public void setScope(SoundScope scope) {
        this.scope = scope;
    }

    /**
     * Which list (Normal or Silent) the menu shows and edits: always the active mode, so what you edit is
     * what you hear. Read from the config, which the mode toggle and the settings screen both change.
     */
    public SoundMode mode() {
        return ModConfig.activeMode();
    }
}
