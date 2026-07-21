package com.github.kdgaming0.enhancedsoundcontrol.gui;

import com.github.kdgaming0.enhancedsoundcontrol.sound.RecentSounds;
import com.github.kdgaming0.enhancedsoundcontrol.sound.SoundTweaks;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Single source of truth for the screen (UI Lib's Screen State Pattern); survives tab switches. */
public final class SoundControlState {

    public enum Tab {
        RECENT("Recent"),
        ALL("All Sounds"),
        EDITED("Edited");

        private final String label;

        Tab(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    private Tab tab = Tab.RECENT;
    private @Nullable Identifier selectedId;
    private String searchQuery = "";
    private String category = SoundNames.CATEGORY_ALL;

    public Tab getTab() {
        return tab;
    }

    public void setTab(Tab tab) {
        this.tab = tab;
    }

    public @Nullable Identifier getSelectedId() {
        return selectedId;
    }

    public void select(Identifier id) {
        this.selectedId = id;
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

    /** Cycles the All-tab category filter. */
    public void cycleCategory() {
        int index = SoundNames.CATEGORIES.indexOf(category);
        category = SoundNames.CATEGORIES.get((index + 1) % SoundNames.CATEGORIES.size());
    }

    public List<RecentSounds.Entry> recentFiltered() {
        return RecentSounds.snapshot().stream()
                .filter(entry -> SoundNames.matchesQuery(entry.id(), searchQuery))
                .toList();
    }

    public List<Identifier> allFiltered() {
        return SoundNames.allSoundIds().stream()
                .filter(id -> SoundNames.CATEGORY_ALL.equals(category)
                        || SoundNames.categoryOf(id).equals(category))
                .filter(id -> SoundNames.matchesQuery(id, searchQuery))
                .toList();
    }

    public List<Identifier> editedFiltered() {
        return SoundTweaks.editedIds().stream()
                .filter(id -> SoundNames.matchesQuery(id, searchQuery))
                .toList();
    }
}
