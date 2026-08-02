package com.github.kdgaming0.enhancedsoundcontrol.gui.components;

import com.daqem.uilib.gui.component.EmptyComponent;
import com.daqem.uilib.gui.widget.ButtonWidget;
import com.daqem.uilib.gui.widget.EditBoxWidget;
import com.github.kdgaming0.enhancedsoundcontrol.gui.SoundControlState;
import com.github.kdgaming0.enhancedsoundcontrol.gui.SoundNames;
import com.github.kdgaming0.enhancedsoundcontrol.gui.UiColors;
import com.github.kdgaming0.enhancedsoundcontrol.sound.RecentSounds;
import com.github.kdgaming0.enhancedsoundcontrol.sound.SoundTweaks;
import com.github.kdgaming0.enhancedsoundcontrol.util.Lang;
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
    private int lastTweakRevision = -1;
    private int lastRecentRevision = -1;    private final ConfirmClicks resetConfirm =
            new ConfirmClicks(RESET_ALL_CLICKS, RESET_ALL_WINDOW_MILLIS, this::updateActionLabel);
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
                0, 0, width - buttonWidth - 6, 20, Lang.text("search.narration"));
        searchBox.setHint(switch (tab) {
            case RECENT -> Lang.text("search.hint.recent");
            case ALL -> Lang.text("search.hint.all", SoundNames.allSoundIds().size());
            case EDITED -> Lang.text(SoundTweaks.isSilentMode() ? "search.hint.allowed" : "search.hint.edited");
        });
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
            boolean silent = SoundTweaks.isSilentMode();
            Component message = switch (tab) {
                case RECENT -> Lang.text(searching ? "empty.recent.search" : "empty.recent");
                case ALL -> Lang.text("empty.all.search");
                case EDITED -> Lang.text(silent
                        ? (searching ? "empty.allowed.search" : "empty.allowed")
                        : (searching ? "empty.edited.search" : "empty.edited"));
            };
            guiGraphics.centeredText(Minecraft.getInstance().font, message, getTotalX() + getWidth() / 2,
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
                                () -> SoundNames.categoryLabel(SoundNames.categoryOf(id)), false))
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
        String resetKey = SoundTweaks.isSilentMode() ? "action.clear_allowed" : "action.reset_all";
        actionButton.setMessage(switch (tab) {
            case RECENT -> Lang.text(RecentSounds.isPaused() ? "action.resume" : "action.pause");
            case ALL -> Lang.text("action.category", SoundNames.categoryLabel(state.getCategory()));
            case EDITED -> resetArmed
                    ? Lang.text("confirm", clicksLeft)
                    : Lang.text(resetKey, SoundTweaks.editedCount());
        });
        actionButton.setTooltip(Tooltip.create(switch (tab) {
            case RECENT -> Lang.text(RecentSounds.isPaused() ? "action.resume.tooltip" : "action.pause.tooltip");
            case ALL -> Lang.text("action.category.tooltip");
            case EDITED -> resetArmed
                    ? Lang.text(resetKey + (clicksLeft == 1
                                ? ".confirm.tooltip.one"
                                : ".confirm.tooltip"), clicksLeft)
                    : Lang.text(resetKey + ".tooltip", RESET_ALL_CLICKS);
        }));
    }
}