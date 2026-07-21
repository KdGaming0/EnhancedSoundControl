package com.github.kdgaming0.enhancedsoundcontrol.gui.components;

import com.daqem.uilib.gui.component.EmptyComponent;
import com.daqem.uilib.gui.widget.ButtonWidget;
import com.daqem.uilib.gui.widget.EditBoxWidget;
import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig;
import com.github.kdgaming0.enhancedsoundcontrol.gui.SoundControlState;
import com.github.kdgaming0.enhancedsoundcontrol.gui.SoundNames;
import com.github.kdgaming0.enhancedsoundcontrol.sound.RecentSounds;
import com.github.kdgaming0.enhancedsoundcontrol.sound.SoundTweaks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * One list tab (Recent / All Sounds / Edited): a search box, one tab-specific
 * action button, and the scrolling sound list. Typing rebuilds only the rows so
 * the search box keeps focus; live data is dirty-checked via revision counters.
 */
public class ListTabComponent extends EmptyComponent {

    /** Where the list (and the screen's tiled list background) starts inside the tab. */
    public static final int LIST_OFFSET = 26;

    private static final int COLOR_EMPTY = 0xFFAAAAAA;

    private final SoundControlState state;
    private final SoundControlState.Tab tab;
    private final SoundListComponent list;
    private final ButtonWidget actionButton;

    private int lastTweakRevision = -1;
    private int lastRecentRevision = -1;

    public ListTabComponent(int width, int height, SoundControlState state) {
        super(0, 0, width, height);
        this.state = state;
        this.tab = state.getTab();

        int buttonWidth = switch (tab) {
            case RECENT -> 70;
            case ALL -> 120;
            case EDITED -> 100;
        };

        EditBoxWidget searchBox = new EditBoxWidget(Minecraft.getInstance().font,
                0, 0, width - buttonWidth - 6, 20, Component.literal("Search sounds"));
        searchBox.setHint(Component.literal(switch (tab) {
            case RECENT -> "Search recent sounds...";
            case ALL -> "Search " + SoundNames.allSoundIds().size() + " sounds...";
            case EDITED -> "Search edited sounds...";
        }));
        searchBox.setMaxLength(64);
        searchBox.setValue(state.getSearchQuery());
        searchBox.setResponder(query -> {
            state.setSearchQuery(query);
            rebuildRows();
        });
        this.addWidget(searchBox);

        this.actionButton = new ButtonWidget(width - buttonWidth, 0, buttonWidth, 20,
                Component.empty(), button -> onAction());
        updateActionLabel();
        this.addWidget(actionButton);

        this.list = new SoundListComponent(width, height - LIST_OFFSET);
        this.list.setY(LIST_OFFSET);
        this.addComponent(list);

        rebuildRows();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY,
                                   float partialTick, int parentWidth, int parentHeight) {
        // Refresh when the underlying data changes from anywhere (sliders, resets, new sounds).
        if (tab == SoundControlState.Tab.EDITED && lastTweakRevision != SoundTweaks.revision()) {
            lastTweakRevision = SoundTweaks.revision();
            rebuildRows();
            updateActionLabel();
        }
        if (tab == SoundControlState.Tab.RECENT && lastRecentRevision != RecentSounds.revision()) {
            lastRecentRevision = RecentSounds.revision();
            if (!RecentSounds.isPaused() && ModConfig.liveUpdateRecentList) {
                rebuildRows();
            }
        }

        if (list.isEmpty()) {
            String message = switch (tab) {
                case RECENT -> "No sounds yet. Play the game and sounds will appear here.";
                case ALL -> "No sounds match your search.";
                case EDITED -> "Nothing edited yet. Sounds you change will show up here.";
            };
            guiGraphics.centeredText(Minecraft.getInstance().font, Component.literal(message),
                    getTotalX() + getWidth() / 2,
                    getTotalY() + LIST_OFFSET + list.getHeight() / 2 - 4, COLOR_EMPTY);
        }
    }

    private void rebuildRows() {
        List<SoundEntryRow> rows = switch (tab) {
            case RECENT -> state.recentFiltered().stream()
                    .map(entry -> new SoundEntryRow(list.rowWidth(), entry.id(), state,
                            () -> SoundNames.timeAgo(entry.lastPlayedMillis()), false))
                    .toList();
            case ALL -> state.allFiltered().stream()
                    .map(id -> new SoundEntryRow(list.rowWidth(), id, state,
                            () -> SoundNames.categoryOf(id), false))
                    .toList();
            case EDITED -> state.editedFiltered().stream()
                    .map(id -> new SoundEntryRow(list.rowWidth(), id, state,
                            () -> SoundTweaks.get(id).summarize(), true))
                    .toList();
        };
        list.setRows(rows);
    }

    private void onAction() {
        switch (tab) {
            case RECENT -> RecentSounds.setPaused(!RecentSounds.isPaused());
            case ALL -> {
                state.cycleCategory();
                rebuildRows();
            }
            case EDITED -> SoundTweaks.resetAll();
        }
        updateActionLabel();
    }

    private void updateActionLabel() {
        actionButton.setMessage(Component.literal(switch (tab) {
            case RECENT -> RecentSounds.isPaused() ? "Resume" : "Pause";
            case ALL -> "Category: " + state.getCategory();
            case EDITED -> "Reset all (" + SoundTweaks.editedCount() + ")";
        }));
    }
}
