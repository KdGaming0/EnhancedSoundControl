package com.github.kdgaming0.enhancedsoundcontrol.gui.components;

import com.daqem.uilib.gui.component.EmptyComponent;
import com.daqem.uilib.gui.widget.ButtonWidget;
import com.daqem.uilib.gui.widget.EditBoxWidget;
import com.github.kdgaming0.enhancedsoundcontrol.gui.SoundControlState;
import com.github.kdgaming0.enhancedsoundcontrol.gui.SoundNames;
import com.github.kdgaming0.enhancedsoundcontrol.gui.UiColors;
import com.github.kdgaming0.enhancedsoundcontrol.sound.RecentSounds;
import com.github.kdgaming0.enhancedsoundcontrol.sound.SoundTweaks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;

/**
 * One list tab (Recent / All Sounds / Edited): search box, action button, sound list.
 */
public class ListTabComponent extends EmptyComponent {

    /**
     * Where the list (and the screen's tiled list background) starts inside the tab.
     */
    public static final int LIST_OFFSET = 26;

    private static final int RESET_ALL_CLICKS = 3;
    private static final long RESET_ALL_WINDOW_MILLIS = 5_000;

    private final SoundControlState state;
    private final SoundControlState.Tab tab;
    private final SoundListComponent list;
    private final ButtonWidget actionButton;
    private final ConfirmClicks resetConfirm =
            new ConfirmClicks(RESET_ALL_CLICKS, RESET_ALL_WINDOW_MILLIS, this::updateActionLabel);

    private int lastTweakRevision = -1;
    private int lastRecentRevision = -1;
    /**
     * Ids currently shown, in order; rebuilding rows is skipped while this is
     * unchanged (e.g. every tweak-revision bump during a slider drag).
     */
    private List<Identifier> lastRowIds = List.of();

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

        this.actionButton = new ButtonWidget(width - buttonWidth, 0, buttonWidth, 20, Component.empty(), button -> onAction());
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
        if (tab == SoundControlState.Tab.EDITED) {
            if (lastTweakRevision != SoundTweaks.revision()) {
                lastTweakRevision = SoundTweaks.revision();
                rebuildRows();
                updateActionLabel();
            }

            resetConfirm.tickTimeout();
        }
        if (tab == SoundControlState.Tab.RECENT && lastRecentRevision != RecentSounds.revision()) {
            lastRecentRevision = RecentSounds.revision();
            if (!RecentSounds.isPaused()) {
                rebuildRows();
            }
        }

        if (list.isEmpty()) {
            boolean searching = !state.getSearchQuery().isBlank();
            String message = switch (tab) {
                case RECENT -> searching
                        ? "No recent sounds match your search."
                        : "No sounds yet. Play the game and sounds will appear here.";
                case ALL -> "No sounds match your search.";
                case EDITED -> searching
                        ? "No edited sounds match your search."
                        : "Nothing edited yet. Sounds you change will show up here.";
            };
            guiGraphics.centeredText(Minecraft.getInstance().font, Component.literal(message), getTotalX() + getWidth() / 2,
                    getTotalY() + LIST_OFFSET + list.getHeight() / 2 - 4, UiColors.MUTED);
        }
    }

    private void rebuildRows() {
        switch (tab) {
            case RECENT -> {
                List<RecentSounds.Entry> entries = state.recentFiltered();
                List<Identifier> ids = entries.stream().map(RecentSounds.Entry::id).toList();
                if (ids.equals(lastRowIds)) return;
                lastRowIds = ids;
                // Entries are mutated in place by RecentSounds, so the meta
                // supplier stays live even across skipped rebuilds.
                list.setRows(entries.stream()
                        .map(entry -> new SoundEntryRow(list.rowWidth(), entry.id(), state,
                                () -> SoundNames.timeAgo(entry.lastPlayedMillis()), false))
                        .toList());
            }
            case ALL -> {
                List<Identifier> ids = state.allFiltered();
                if (ids.equals(lastRowIds)) return;
                lastRowIds = ids;
                list.setRows(ids.stream()
                        .map(id -> new SoundEntryRow(list.rowWidth(), id, state,
                                () -> SoundNames.categoryOf(id), false))
                        .toList());
            }
            case EDITED -> {
                List<Identifier> ids = state.editedFiltered();
                if (ids.equals(lastRowIds)) return;
                lastRowIds = ids;
                list.setRows(ids.stream()
                        .map(id -> new SoundEntryRow(list.rowWidth(), id, state,
                                () -> SoundTweaks.summaryFor(id), true))
                        .toList());
            }
        }
    }

    private void onAction() {
        switch (tab) {
            case RECENT -> {
                RecentSounds.setPaused(!RecentSounds.isPaused());
                if (!RecentSounds.isPaused()) {
                    rebuildRows();
                }
            }
            case ALL -> {
                state.cycleCategory();
                rebuildRows();
            }
            case EDITED -> {
                if (resetConfirm.click()) {
                    SoundTweaks.resetAll();
                }
            }
        }
        updateActionLabel();
    }

    private void updateActionLabel() {
        boolean resetArmed = resetConfirm.isArmed();
        int clicksLeft = resetConfirm.clicksLeft();
        actionButton.setMessage(Component.literal(switch (tab) {
            case RECENT -> RecentSounds.isPaused() ? "Resume" : "Pause";
            case ALL -> "Category: " + state.getCategory();
            case EDITED -> resetArmed
                    ? "Sure? (" + clicksLeft + ")"
                    : "Reset all (" + SoundTweaks.editedCount() + ")";
        }));
        actionButton.setTooltip(Tooltip.create(Component.literal(switch (tab) {
            case RECENT -> RecentSounds.isPaused()
                    ? "Resume live updates. Sounds kept playing in the background and will reappear."
                    : "Freeze this list so a sound you want to click stops jumping around. Sounds are still recorded while paused.";
            case ALL -> "Cycle which category of sounds is shown.";
            case EDITED -> resetArmed
                    ? "Click " + clicksLeft + " more time" + (clicksLeft == 1 ? "" : "s")
                      + " to remove every tweak, including island overrides. This cannot be undone."
                    : "Remove every tweak, including island overrides. Requires " + RESET_ALL_CLICKS
                      + " clicks and cannot be undone.";
        })));
    }
}