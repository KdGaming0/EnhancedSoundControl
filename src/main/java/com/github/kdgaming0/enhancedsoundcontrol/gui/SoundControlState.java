package com.github.kdgaming0.enhancedsoundcontrol.gui;

import com.github.kdgaming0.enhancedsoundcontrol.config.EnhancedSoundControlConfig;
import com.github.kdgaming0.enhancedsoundcontrol.hypixel.SkyBlockIslands;
import com.github.kdgaming0.enhancedsoundcontrol.sound.RecentSounds;
import com.github.kdgaming0.enhancedsoundcontrol.sound.SoundTweaks;
import com.github.kdgaming0.enhancedsoundcontrol.util.Lang;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Single source of truth for the screen; shared so it survives reopening the menu.
 */
public final class SoundControlState {

    private static final SoundControlState INSTANCE = new SoundControlState();
    private Tab tab = Tab.RECENT;
    private @Nullable Identifier selectedId;
    private String searchQuery = "";
    private String category = SoundNames.CATEGORY_ALL;
    private @Nullable String editorIsland;
    private Sheet sheet = Sheet.NONE;

    private SoundControlState() {
    }

    public static SoundControlState shared() {
        return INSTANCE;
    }

    /**
     * Called once per screen open; drops state that must not leak between contexts.
     */
    public void onScreenOpened() {
        sheet = Sheet.NONE;
        editorIsland = null;
        RecentSounds.setPaused(!EnhancedSoundControlConfig.liveUpdateRecentList);
    }

    public Tab getTab() {
        return tab;
    }

    public void setTab(Tab tab) {
        this.tab = tab;
        setSheet(Sheet.NONE);
    }

    public @Nullable Identifier getSelectedId() {
        return selectedId;
    }

    public void select(Identifier id) {
        if (id.equals(this.selectedId)) return;
        this.selectedId = id;
        setSheet(Sheet.NONE);
    }

    /**
     * The island the island editor is editing, or null when none is selected yet.
     */
    public @Nullable String getEditorIsland() {
        return editorIsland;
    }

    public void setEditorIsland(@Nullable String island) {
        this.editorIsland = island;
    }

    /**
     * Label for the copy sheet's source scope, e.g. "Everywhere" or "Dwarven Mines".
     */
    public String editorIslandLabel() {
        return editorIsland == null ? Lang.get("island.everywhere") : SkyBlockIslands.displayName(editorIsland);
    }

    public Sheet getSheet() {
        return sheet;
    }

    public void setSheet(Sheet sheet) {
        this.sheet = sheet;
        if (sheet == Sheet.NONE) {
            editorIsland = null;
        }
    }

    public String getSearchQuery() {
        return searchQuery;
    }

    public void setSearchQuery(@Nullable String query) {
        this.searchQuery = query == null ? "" : query;
    }

    public String getCategory() {
        return category;
    }

    public void cycleCategory() {
        int index = SoundNames.CATEGORIES.indexOf(category);
        category = SoundNames.CATEGORIES.get((index + 1) % SoundNames.CATEGORIES.size());
    }

    public List<RecentSounds.Entry> recentFiltered() {
        String query = SoundNames.normalizeQuery(searchQuery);
        return RecentSounds.snapshot().stream()
                .filter(entry -> SoundNames.matchesNormalized(entry.id(), query))
                .toList();
    }

    public List<Identifier> allFiltered() {
        String query = SoundNames.normalizeQuery(searchQuery);
        boolean allCategories = SoundNames.CATEGORY_ALL.equals(category);
        return SoundNames.allSoundIds().stream()
                .filter(id -> allCategories || SoundNames.categoryOf(id).equals(category))
                .filter(id -> SoundNames.matchesNormalized(id, query))
                .toList();
    }

    public List<Identifier> editedFiltered() {
        String query = SoundNames.normalizeQuery(searchQuery);
        return SoundTweaks.editedIds().stream()
                .filter(id -> SoundNames.matchesNormalized(id, query))
                .toList();
    }

    public enum Tab {
        RECENT("tab.recent"),
        ALL("tab.all"),
        EDITED("tab.edited");

        private final String translationKey;

        Tab(String translationKey) {
            this.translationKey = translationKey;
        }

        public Component label() {
            // In silent mode the Edited tab is exactly the allowlist, so name it that.
            if (this == EDITED && SoundTweaks.isSilentMode()) {
                return Lang.text("tab.allowed");
            }
            return Lang.text(translationKey);
        }
    }

    /**
     * What the list area is showing: the sound list, the island editor, or the copy sheet.
     */
    public enum Sheet {
        NONE,
        ISLAND_EDITOR,
        COPY_PICKER
    }
}
