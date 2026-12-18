package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.daqem.uilib.gui.AbstractScreen;
import com.daqem.uilib.gui.widget.ButtonWidget;
import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.CatalogEntry;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.SoundCatalog;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.SoundIds;
import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig;
import com.github.kdgaming0.enhancedsoundcontrol.playback.SoundPreview;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundEntry;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundMode;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundScope;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundSettings;
import com.github.kdgaming0.enhancedsoundcontrol.ui.*;
import eu.midnightdust.lib.config.MidnightConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl.PLAY_LOG;
import static com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl.SOUND_SETTINGS;

/**
 * The sound menu: one screen with the sound list on the left and the selected sound on the right.
 * Opened through {@link SoundMenu#requestOpen()}.
 */
public class SoundMenuScreen extends AbstractScreen implements SoundRow.Host {

    private static final int MARGIN = 8;
    private static final int GAP = 4;
    private static final int TITLE_Y = 12;
    private static final int HEADER_Y = 3;
    private static final int HEADER_BUTTON_PADDING = 8;
    private static final int CARD_TOP = HEADER_Y + 20 + GAP;
    private static final int CARD_PADDING = 8;
    private static final int TABS_TOP = CARD_TOP + CARD_PADDING;
    private static final int WIDEST_EDITED_COUNT = 999;
    private static final int BUTTON_HEIGHT = 20;
    private static final int FILTER_TOP = TABS_TOP + ViewTabButton.HEIGHT + GAP;
    private static final int FILTER_HEIGHT = 16;
    private static final int MIN_SEARCH_WIDTH = 80;
    private static final int SEARCH_MAX_LENGTH = 64;
    private static final int NO_MOUSE = -10_000;
    private static final long PLAY_REFRESH_MS = 1000;
    private static final Component SILENT_NOTE = Component.translatable("enhancedsoundcontrol.menu.silent_note");


    private final SoundCatalog catalog;
    private final SoundMenuState state = new SoundMenuState();

    private SoundListWidget list;
    private SoundDetailPanel detail;
    private ThinScrollContainer detailScroll;
    private @Nullable Identifier detailShownFor;
    private int headerButtonsLeft;
    private boolean builtOnSkyBlock;
    private final List<Dropdown<?>> dropdowns = new ArrayList<>();
    private List<SoundRow> allRows = List.of();
    private final Map<Identifier, SoundRow> recentRowCache = new HashMap<>();
    private ListFilter shownFilter;
    private SoundSettings shownSettings;
    private int shownLogVersion;
    private long shownPlaysAt;

    private SoundSettings summarySettings;
    private SoundMode summaryMode;
    private @Nullable SoundScope summaryIsland;
    private final Map<Identifier, List<SoundSummary.Badge>> summaries = new HashMap<>();

    private int cachedEditedTabCount = -1;
    private @Nullable Component cachedEditedTabLabel;
    private int cachedCategorySummaryVersion = -1;
    private @Nullable Component cachedCategorySummary;
    private static final Component TAB_RECENT = Component.translatable("enhancedsoundcontrol.menu.view.recent");
    private static final Component TAB_ALL = Component.translatable("enhancedsoundcontrol.menu.view.all");
    private static final Component TAB_EDITED_EMPTY = Component.translatable("enhancedsoundcontrol.menu.view.edited");
    private static final Component CATEGORY_ALL = Component.translatable("enhancedsoundcontrol.menu.category.all");
    private static final Component CATEGORY_SKYBLOCK_MUSIC =
            Component.translatable("enhancedsoundcontrol.menu.category.skyblock_music");
    private static final Component[] SORT_NAMES = buildSortNames();
    private static final Component[] CATEGORY_NAMES = buildCategoryNames();

    private static Component[] buildSortNames() {
        SoundSort[] values = SoundSort.values();
        Component[] names = new Component[values.length];
        for (int i = 0; i < values.length; i++) {
            names[i] = Component.translatable("enhancedsoundcontrol.menu.sort." + values[i].name().toLowerCase(Locale.ROOT));
        }
        return names;
    }

    private static Component[] buildCategoryNames() {
        SoundSource[] values = SoundSource.values();
        Component[] names = new Component[values.length];
        for (int i = 0; i < values.length; i++) {
            names[i] = Component.translatable("enhancedsoundcontrol.menu.category." + values[i].getName());
        }
        return names;
    }

    public SoundMenuScreen() {
        super(Component.translatable("enhancedsoundcontrol.menu.title"));
        EnhancedSoundControl.SOUND_FINDER.stop(); // back in the menu: the markers have done their job
        this.catalog = SoundCatalog.build(Minecraft.getInstance().getSoundManager(),
                EnhancedSoundControl.PLAY_LOG::heardCategories);
    }

    @Override
    protected void init() {
        int columnWidth = (this.width - 3 * MARGIN) / 2;
        int innerX = MARGIN + CARD_PADDING;
        int innerWidth = columnWidth - 2 * CARD_PADDING;
        int listTop = FILTER_TOP + FILTER_HEIGHT + GAP;
        int listHeight = this.height - MARGIN - CARD_PADDING - listTop;
        double previousScroll = this.list != null ? this.list.scrollAmount() : 0;
        dropdowns.clear();
        this.builtOnSkyBlock = EnhancedSoundControl.ISLANDS.onSkyBlock();
        if (!builtOnSkyBlock) {
            state.clearSelectedIslands();
            state.setSkyBlockMusic(false);
        }

        addHeaderButtons();
        ResetAllButton resetAll = new ResetAllButton(innerX + innerWidth, TABS_TOP, ViewTabButton.HEIGHT,
                Component.translatable("enhancedsoundcontrol.menu.reset_all"),
                () -> !SOUND_SETTINGS.edited(state.mode()).isEmpty(), this::confirmResetAll);
        addViewTabs(innerX, innerWidth - resetAll.getWidth() - GAP, listTop, innerWidth, listHeight);
        addWidget(resetAll);

        Dropdown<SoundSort> sort = Dropdown.<SoundSort>builder(Component.translatable("enhancedsoundcontrol.menu.sort"))
                .options(List.of(SoundSort.values()), SoundMenuScreen::sortName)
                .selected(option -> state.sort() == option)
                .onPick(state::setSort)
                .summary(() -> sortName(state.sort()))
                .build(0, FILTER_TOP, 0);
        List<CategoryOption> categoryOptions = new ArrayList<>(SoundSource.values().length + 1);
        if (builtOnSkyBlock) {
            categoryOptions.add(CategoryOption.SKYBLOCK_MUSIC);
        }
        for (SoundSource source : SoundSource.values()) {
            categoryOptions.add(new CategoryOption.Source(source));
        }
        Dropdown<CategoryOption> categories = Dropdown.<CategoryOption>builder(
                        Component.translatable("enhancedsoundcontrol.menu.category"))
                .options(categoryOptions, SoundMenuScreen::categoryOptionName)
                .selected(this::isCategoryOptionSelected)
                .onPick(this::toggleCategoryOption)
                .clearOption(Component.translatable("enhancedsoundcontrol.menu.category.all"), state::clearCategories)
                .summary(this::categorySummary)
                .multiSelect()
                .build(0, FILTER_TOP, 0);

        int sortWidth = sort.preferredWidth();
        int categoryWidth = categories.preferredWidth();
        if (innerWidth - sortWidth - categoryWidth - 2 * GAP < MIN_SEARCH_WIDTH) {
            int dropdownCap = (innerWidth - 2 * GAP) / 4;
            sortWidth = Math.min(sortWidth, dropdownCap);
            categoryWidth = Math.min(categoryWidth, dropdownCap);
        }
        int searchWidth = innerWidth - sortWidth - categoryWidth - 2 * GAP;
        sort.setX(innerX + searchWidth + GAP);
        sort.setWidth(sortWidth);
        categories.setX(sort.getX() + sortWidth + GAP);
        categories.setWidth(categoryWidth);

        SearchField search = new SearchField(this.font, innerX, FILTER_TOP, searchWidth, FILTER_HEIGHT,
                Component.translatable("enhancedsoundcontrol.menu.search"));
        search.setMaxLength(SEARCH_MAX_LENGTH);
        String hint = Text.ellipsize(this.font, Component.translatable("enhancedsoundcontrol.menu.search.hint")
                .getString(), search.getInnerWidth());
        search.setHint(Component.literal(hint).withStyle(EditBox.SEARCH_HINT_STYLE));
        search.setValue(state.query());
        search.setResponder(state::setQuery);
        addWidget(search);
        addWidget(sort);
        dropdowns.add(sort);
        addWidget(categories);
        dropdowns.add(categories);

        this.list = new SoundListWidget(innerWidth, listHeight, entry -> state.select(entry.id()));
        this.list.setX(innerX);
        this.list.setY(listTop);
        addWidget(this.list);

        List<SoundRow> rows = new ArrayList<>(catalog.size());
        for (CatalogEntry entry : catalog.entries()) {
            rows.add(newRow(entry, null));
        }
        this.allRows = rows;
        this.recentRowCache.clear();
        this.shownFilter = null;
        refreshList(NO_MOUSE, NO_MOUSE);
        this.list.setScrollAmount(previousScroll);

        int detailHeight = this.height - CARD_TOP - MARGIN;
        this.detail = new SoundDetailPanel(0, 0, columnWidth, detailHeight, state, catalog, builtOnSkyBlock);
        this.detailScroll = new ThinScrollContainer(columnWidth, detailHeight);
        this.detailScroll.setX(2 * MARGIN + columnWidth);
        this.detailScroll.setY(CARD_TOP);
        this.detailScroll.addComponent(this.detail);
        this.detail.fitHeight(detailHeight);
        this.detailScroll.uilib$updateParentPosition(this.detailScroll.uilib$getParentX(),
                this.detailScroll.uilib$getParentY());
        addWidget(this.detailScroll);
        this.detailShownFor = state.selected();
        if (detail.editingDropdown() != null) {
            dropdowns.add(detail.editingDropdown());
        }

        setInitialFocus(search);

        super.init();
    }

    private void addHeaderButtons() {
        int closeX = this.width - MARGIN - CloseButton.SIZE;
        Component settingsLabel = Component.translatable("enhancedsoundcontrol.menu.settings");
        int settingsWidth = this.font.width(settingsLabel) + 2 * HEADER_BUTTON_PADDING;
        int settingsX = closeX - GAP - settingsWidth;
        int segmentWidth = ModeSegment.segmentWidth();
        int silentX = settingsX - GAP - segmentWidth;
        int normalX = silentX - segmentWidth;
        this.headerButtonsLeft = normalX;
        addWidget(new ButtonWidget(settingsX, HEADER_Y, settingsWidth, BUTTON_HEIGHT, settingsLabel,
                _ -> Minecraft.getInstance().gui.setScreen(
                        MidnightConfig.getScreen(this, EnhancedSoundControl.MOD_ID))));

        addWidget(new ModeSegment(normalX, HEADER_Y, segmentWidth, BUTTON_HEIGHT, SoundMode.NORMAL));
        addWidget(new ModeSegment(silentX, HEADER_Y, segmentWidth, BUTTON_HEIGHT, SoundMode.SILENT));

        addWidget(new CloseButton(closeX, HEADER_Y + (BUTTON_HEIGHT - CloseButton.SIZE) / 2,
                Component.translatable("enhancedsoundcontrol.menu.close"),
                Component.translatable("enhancedsoundcontrol.menu.close.tooltip"), this::onClose));
    }

    /**
     * Vanilla tab buttons with a vanilla {@link TabManager} deciding which is selected. The tabs have no
     * content of their own, so the manager's add/remove callbacks do nothing; selecting a tab sets the view.
     */
    private void addViewTabs(int x, int tabsWidth, int listTop, int listWidth, int listHeight) {
        TabManager tabManager = new TabManager(_ -> {
        }, _ -> {
        }, tab -> state.setView(((ViewTabButton.ViewTab) tab).view()), _ -> {
        });
        tabManager.setTabArea(new ScreenRectangle(x, listTop, listWidth, listHeight));

        SoundView[] views = SoundView.values();
        int[] widths = new int[views.length];
        for (int i = 0; i < views.length; i++) {
            Component widest = views[i] == SoundView.EDITED ? viewLabel(views[i], WIDEST_EDITED_COUNT)
                    : viewLabel(views[i], 0);
            widths[i] = this.font.width(widest) + 2 * ViewTabButton.PADDING_X;
        }
        capWidths(widths, tabsWidth);
        int tabX = x;
        for (int i = 0; i < views.length; i++) {
            SoundView view = views[i];
            int tabWidth = widths[i];
            ViewTabButton.ViewTab tab = new ViewTabButton.ViewTab(view,
                    view == SoundView.EDITED ? this::editedTabLabel
                            : view == SoundView.RECENT ? () -> TAB_RECENT : () -> TAB_ALL);
            addWidget(new ViewTabButton(tabManager, tab, tabX, TABS_TOP, tabWidth));
            if (view == state.view()) {
                tabManager.setCurrentTab(tab, false);
            }
            tabX += tabWidth;
        }
    }

    /**
     * Lowers the widest of {@code widths} to a common cap, just enough for their sum to fit {@code room}.
     */
    private static void capWidths(int[] widths, int room) {
        int total = Arrays.stream(widths).sum();
        if (total <= room) {
            return;
        }
        int cap = Arrays.stream(widths).max().orElse(0);
        while (cap > 0 && total > room) {
            cap--;
            total = 0;
            for (int width : widths) {
                total += Math.min(width, cap);
            }
        }
        for (int i = 0; i < widths.length; i++) {
            widths[i] = Math.min(widths[i], cap);
        }
    }

    /**
     * Asks on vanilla's confirm screen, then comes back to this same menu with everything as it was.
     */
    private void confirmResetAll() {
        SoundMode mode = state.mode();
        int count = SOUND_SETTINGS.edited(mode).size();
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gui.setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed) {
                SOUND_SETTINGS.resetMode(mode);
            }
            minecraft.gui.setScreen(this);
        },
                Component.translatable("enhancedsoundcontrol.menu.reset_all.title"),
                Component.translatable("enhancedsoundcontrol.menu.reset_all.message", count, modeName(mode)),
                Component.translatable("enhancedsoundcontrol.menu.reset_all.confirm"),
                CommonComponents.GUI_CANCEL));
    }

    private static Component modeName(SoundMode mode) {
        return Component.translatable("enhancedsoundcontrol.mode." + mode.id());
    }

    private static Component sortName(SoundSort sort) {
        return SORT_NAMES[sort.ordinal()];
    }

    @Override
    public boolean isSelected(Identifier id) {
        return id.equals(state.selected());
    }

    @Override
    public List<SoundSummary.Badge> badges(Identifier id) {
        return summaryOf(id);
    }

    private SoundRow newRow(CatalogEntry entry, @Nullable Runnable reset) {
        return new SoundRow(entry, list.rowWidth(), this, reset);
    }

    private Component editedTabLabel() {
        int count = SOUND_SETTINGS.edited(state.mode()).size();
        if (count != cachedEditedTabCount || cachedEditedTabLabel == null) {
            cachedEditedTabCount = count;
            cachedEditedTabLabel = viewLabel(SoundView.EDITED, count);
        }
        return cachedEditedTabLabel;
    }

    /**
     * Recent view rows, one per sound heard this session. Their categories are the ones actually heard,
     * which may be newer than the catalog's (built when the menu opened). Existing rows are reused while
     * their heard categories stay the same, keeping their cached text layouts across per-second refreshes.
     */
    private List<SoundRow> recentRows() {
        var heardList = PLAY_LOG.heardSounds();
        List<SoundRow> rows = new ArrayList<>(heardList.size());
        for (var heard : heardList) {
            Identifier id = heard.id();
            SoundRow existing = recentRowCache.get(id);
            if (existing != null && existing.entry().categories().equals(heard.categories())) {
                rows.add(existing);
            } else {
                CatalogEntry known = catalog.entryFor(id);
                SoundRow fresh = newRow(new CatalogEntry(known.id(), known.name(),
                        Set.copyOf(heard.categories()), known.plainName()), null);
                recentRowCache.put(id, fresh);
                rows.add(fresh);
            }
        }
        if (recentRowCache.size() > heardList.size() + 32) {
            Set<Identifier> active = HashSet.newHashSet(heardList.size());
            for (var heard : heardList) {
                active.add(heard.id());
            }
            recentRowCache.keySet().retainAll(active);
        }
        return rows;
    }

    /**
     * A row's badges, cached until the settings, the mode or the current island change.
     */
    private List<SoundSummary.Badge> summaryOf(Identifier id) {
        SoundSettings settings = SOUND_SETTINGS.snapshot();
        SoundScope island = EnhancedSoundControl.ISLANDS.currentIsland();
        if (settings != summarySettings || state.mode() != summaryMode || !Objects.equals(island, summaryIsland)) {
            summarySettings = settings;
            summaryMode = state.mode();
            summaryIsland = island;
            summaries.clear();
        }
        SoundEntry entry = settings.entry(summaryMode, id);
        if (entry.isEmpty()) {
            return List.of();
        }
        return summaries.computeIfAbsent(id,
                sound -> SoundSummary.of(entry, summaryMode, summaryIsland));
    }

    /**
     * A tab's label; Edited carries the number of edited sounds in the accent colour ("Edited 4"), or no
     * number when there are none.
     */
    private static Component viewLabel(SoundView view, int editedCount) {
        return switch (view) {
            case RECENT -> TAB_RECENT;
            case ALL -> TAB_ALL;
            case EDITED -> editedCount == 0 ? TAB_EDITED_EMPTY
                    : Component.translatable("enhancedsoundcontrol.menu.view.edited.count",
                    Component.literal(String.valueOf(editedCount)).withColor(Palette.rgb(Palette.ACCENT)));
        };
    }

    /**
     * Edited view rows, built fresh from the store; each has a reset button.
     */
    private List<SoundRow> editedRows() {
        SoundMode mode = state.mode();
        return SOUND_SETTINGS.edited(mode).keySet().stream()
                .map(catalog::entryFor)
                .map(entry -> newRow(entry, () -> resetSound(mode, entry)))
                .toList();
    }

    /**
     * A row's reset: at once when the sound has only an Everywhere value (cheap to set again), but on
     * vanilla's confirm screen when it would also remove island overrides.
     */
    private void resetSound(SoundMode mode, CatalogEntry sound) {
        SoundEntry entry = SOUND_SETTINGS.edited(mode).get(sound.id());
        int islands = entry == null ? 0 : entry.islands().size();
        if (islands == 0) {
            SOUND_SETTINGS.resetSound(mode, sound.id());
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gui.setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed) {
                SOUND_SETTINGS.resetSound(mode, sound.id());
            }
            minecraft.gui.setScreen(this);
        },
                Component.translatable("enhancedsoundcontrol.menu.reset_sound.title", sound.name()),
                Component.translatable(islands == 1
                        ? "enhancedsoundcontrol.menu.reset_sound.message.one"
                        : "enhancedsoundcontrol.menu.reset_sound.message", islands),
                Component.translatable("enhancedsoundcontrol.menu.reset_sound.confirm"),
                CommonComponents.GUI_CANCEL));
    }

    private static Component categoryName(SoundSource category) {
        return CATEGORY_NAMES[category.ordinal()];
    }

    private static Component categoryOptionName(CategoryOption option) {
        return switch (option) {
            case CategoryOption.SkyBlockMusic ignored -> CATEGORY_SKYBLOCK_MUSIC;
            case CategoryOption.Source(SoundSource source) -> categoryName(source);
        };
    }

    private boolean isCategoryOptionSelected(CategoryOption option) {
        return switch (option) {
            case CategoryOption.SkyBlockMusic ignored -> state.skyBlockMusic();
            case CategoryOption.Source(SoundSource source) -> state.categories().contains(source);
        };
    }

    private void toggleCategoryOption(CategoryOption option) {
        switch (option) {
            case CategoryOption.SkyBlockMusic ignored -> state.toggleSkyBlockMusic();
            case CategoryOption.Source(SoundSource source) -> state.toggleCategory(source);
        }
    }

    /**
     * "All categories", one name, two names, or "3 categories".
     */
    private Component categorySummary() {
        int version = state.categoriesVersion();
        if (version == cachedCategorySummaryVersion && cachedCategorySummary != null) {
            return cachedCategorySummary;
        }
        cachedCategorySummaryVersion = version;
        Set<SoundSource> picked = state.categories();
        boolean sbMusic = state.skyBlockMusic();
        int count = picked.size() + (sbMusic ? 1 : 0);
        if (count == 0) {
            cachedCategorySummary = CATEGORY_ALL;
        } else if (count > 2) {
            cachedCategorySummary = Component.translatable("enhancedsoundcontrol.menu.category.count", count);
        } else {
            Component first = null;
            Component second = null;
            if (sbMusic) {
                first = CATEGORY_SKYBLOCK_MUSIC;
            }
            for (SoundSource source : SoundSource.values()) {
                if (picked.contains(source)) {
                    if (first == null) {
                        first = categoryName(source);
                    } else {
                        second = categoryName(source);
                        break;
                    }
                }
            }
            cachedCategorySummary = second == null ? first
                    : Component.translatable("enhancedsoundcontrol.menu.category.pair", first, second);
        }
        return cachedCategorySummary;
    }

    /**
     * Rebuilds the list when what it shows is out of date. Called every frame, it compares against what
     * the list was last built for: the view, sort, search and categories; the settings when the view or
     * sort depends on them (Edited, Edited first), and the play log when they depend on it (Recent, and
     * the sorts by plays).
     *
     * <p>New plays are held back while the mouse is over the list, so rows don't move under the cursor
     * just as the player aims at one; they come in once it leaves.
     */
    private void refreshList(int mouseX, int mouseY) {
        SoundView view = state.view();
        SoundSort sort = state.sort();
        SoundMode mode = state.mode();
        String query = state.query();
        Set<SoundSource> categories = state.categories();
        boolean skyBlockMusic = state.skyBlockMusic();
        boolean filterChanged = shownFilter == null
                || shownFilter.view() != view
                || shownFilter.sort() != sort
                || shownFilter.mode() != mode
                || shownFilter.skyBlockMusic() != skyBlockMusic
                || !shownFilter.query().equals(query)
                || !shownFilter.categories().equals(categories);
        boolean followsSettings = view == SoundView.EDITED || sort.usesSettings();
        boolean followsPlays = view == SoundView.RECENT || sort.usesPlays();
        SoundSettings settings = followsSettings ? SOUND_SETTINGS.snapshot() : null;
        int logVersion = followsPlays ? PLAY_LOG.version() : 0;
        long now = Util.getMillis();
        boolean newPlays = logVersion != shownLogVersion && now - shownPlaysAt >= PLAY_REFRESH_MS;
        if (!filterChanged && settings == shownSettings
                && (!newPlays || list.isMouseOver(mouseX, mouseY))) {
            return;
        }
        boolean firstBuild = shownFilter == null;
        ListFilter filter = filterChanged
                ? new ListFilter(view, sort, mode, query, Set.copyOf(categories), skyBlockMusic)
                : shownFilter;
        shownFilter = filter;
        shownSettings = settings;
        shownLogVersion = logVersion;
        shownPlaysAt = now;

        List<SoundRow> source = switch (filter.view()) {
            case RECENT -> recentRows();
            case ALL -> allRows;
            case EDITED -> editedRows();
        };
        SoundSearch search = SoundSearch.parse(filter.query());
        boolean noCategoryFilter = filter.categories().isEmpty() && !filter.skyBlockMusic();
        boolean noSearch = search.isEmpty();
        List<SoundRow> filtered;
        if (noCategoryFilter && noSearch) {
            filtered = new ArrayList<>(source);
        } else {
            filtered = new ArrayList<>(source.size());
            for (SoundRow row : source) {
                if ((noCategoryFilter || matchesCategoryFilter(row, filter))
                        && (noSearch || row.matches(search))) {
                    filtered.add(row);
                }
            }
        }
        if (!(filter.view() == SoundView.ALL && filter.sort() == SoundSort.NAME)) {
            Comparator<CatalogEntry> order = filter.sort().comparator(PLAY_LOG,
                    SOUND_SETTINGS.edited(filter.mode()).keySet(), Minecraft.getInstance().player);
            filtered.sort((a, b) -> order.compare(a.entry(), b.entry()));
        }
        list.setRows(filtered);
        list.setScrollAmount(filterChanged && !firstBuild ? 0 : list.scrollAmount());
    }

    /**
     * The title, and in Silent mode a red note after it, since that mode mutes most of the game. Laid out
     * each frame as the mode can change: centred, else from the left; when both don't fit the note wins over
     * the title, and nothing ever runs under the header buttons.
     */
    private void extractTitle(GuiGraphicsExtractor graphics) {
        Component note = state.mode() == SoundMode.SILENT ? SILENT_NOTE : null;
        int titleWidth = this.font.width(this.title);
        int noteWidth = note == null ? 0 : this.font.width(note);
        int room = headerButtonsLeft - GAP - MARGIN;
        boolean showTitle = true;
        int width = titleWidth + (note == null ? 0 : 2 * GAP + noteWidth);
        if (width > room && note != null) {
            showTitle = false;
            width = noteWidth;
        }
        if (width > room) {
            return;
        }
        int x = (this.width - width) / 2;
        if (x + width + GAP > headerButtonsLeft) {
            x = MARGIN;
        }
        if (showTitle) {
            graphics.text(this.font, this.title, x, TITLE_Y, Palette.TEXT, true);
            x += titleWidth + 2 * GAP;
        }
        if (note != null) {
            graphics.text(this.font, note, x, TITLE_Y, Palette.DANGER, true);
        }
    }

    private Component emptyListMessage() {
        if (state.view() == SoundView.RECENT && !PLAY_LOG.hasHeard()) {
            return Component.translatable("enhancedsoundcontrol.menu.list.none_heard");
        }
        if (state.view() == SoundView.EDITED && SOUND_SETTINGS.edited(state.mode()).isEmpty()) {
            return Component.translatable("enhancedsoundcontrol.menu.list.none_edited");
        }
        return Component.translatable("enhancedsoundcontrol.menu.list.no_match");
    }

    @Override
            //? if <26.4 {
    public void extractBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        //?} else {
    /*public void extractBackground(@NotNull GuiGraphicsExtractor graphics) {
        super.extractBackground(graphics);
    *///?}
        int cardBottom = detailScroll.getBottom();
        card(graphics, MARGIN, CARD_TOP, list.getRight() + CARD_PADDING, cardBottom);
        card(graphics, detailScroll.getX(), detailScroll.getY(), detailScroll.getRight(), cardBottom);
        int dividerY = TABS_TOP + ViewTabButton.HEIGHT - 1; // under the tabs; the selected one's underline covers it
        graphics.fill(list.getX(), dividerY, list.getRight(), dividerY + 1, Palette.DIVIDER);
    }

    /**
     * A framed card: dark fill with a faint 1px border.
     */
    private static void card(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom) {
        graphics.fill(left, top, right, bottom, Palette.CARD);
        graphics.outline(left, top, right - left, bottom - top, Palette.CARD_BORDER);
    }

    @Override
            //? if <26.4 {
    public void extractRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        //?} else {
    /*public void extractRenderState(@NotNull GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
    *///?}
        if (EnhancedSoundControl.ISLANDS.onSkyBlock() != builtOnSkyBlock) {
            rebuildWidgets();
        }
        refreshList(mouseX, mouseY);
        fitDetail();

        boolean overPopup = false;
        for (Dropdown<?> value : dropdowns) {
            if (value.isOverPopup(mouseX, mouseY)) {
                overPopup = true;
                break;
            }
        }
        //? if <26.4 {
        int shownMouseX = overPopup ? NO_MOUSE : mouseX;
        int shownMouseY = overPopup ? NO_MOUSE : mouseY;
        super.extractRenderState(graphics, shownMouseX, shownMouseY, partialTick);
        //?} else {
        /*if (overPopup) {
            graphics.extractWithoutMouse(() -> super.extractRenderState(graphics));
        } else {
            super.extractRenderState(graphics);
        }
        *///?}

        extractTitle(graphics);
        if (list.isEmpty()) {
            int y = list.getY() + MARGIN;
            for (FormattedCharSequence line : this.font.split(emptyListMessage(), list.getWidth() - 2 * MARGIN)) {
                graphics.centeredText(this.font, line, list.getX() + list.getWidth() / 2, y, Palette.TEXT_FAINT);
                y += this.font.lineHeight + 2;
            }
        }

        graphics.nextStratum();
        for (Dropdown<?> dropdown : dropdowns) {
            dropdown.extractPopup(graphics, mouseX, mouseY);
        }
    }

    @Override
    public boolean keyPressed(@NotNull KeyEvent event) {
        if (event.isEscape()) {
            for (Dropdown<?> dropdown : dropdowns) {
                if (dropdown.isOpen()) {
                    dropdown.close();
                    return true;
                }
            }
        }
        if (closesMenu(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    /**
     * The menu key closes the menu too, like a toggle. When the key is ordinary typing (S with no modifier,
     * Shift or AltGr) it types into a focused text box instead.
     */
    private boolean closesMenu(KeyEvent event) {
        return SoundMenu.isMenuKey(event)
                && !(ModConfig.modifierKey.typesText() && getFocused() instanceof EditBox);
    }

    /**
     * The detail panel grows with its content and scrolls in its card; a newly selected sound starts at
     * the top.
     */
    private void fitDetail() {
        detail.fitHeight(detailScroll.getHeight());
        Identifier selected = state.selected();
        if (!Objects.equals(selected, detailShownFor)) {
            detailShownFor = selected;
            detailScroll.setScrollAmount(0);
        } else {
            detailScroll.setScrollAmount(detailScroll.scrollAmount()); // clamped if the content shrank
        }
    }

    /**
     * An open popup takes the wheel, so the detail card doesn't scroll away under the Editing popup.
     */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        for (Dropdown<?> dropdown : dropdowns) {
            if (dropdown.isOverPopup(mouseX, mouseY)) {
                return dropdown.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    /**
     * A click outside an open dropdown only closes it. A click on one goes straight to it: the Editing
     * dropdown's popup can reach past the detail card, where the card's scroll container wouldn't pass
     * the click on.
     */
    @Override
    public boolean mouseClicked(@NotNull MouseButtonEvent event, boolean doubleClick) {
        for (Dropdown<?> dropdown : dropdowns) {
            if (dropdown.isOpen()) {
                if (dropdown.isMouseOver(event.x(), event.y())) {
                    return dropdown.mouseClicked(event, doubleClick);
                }
                dropdown.close();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private static boolean matchesCategoryFilter(SoundRow row, ListFilter filter) {
        if (filter.categories().isEmpty() && !filter.skyBlockMusic()) {
            return true;
        }
        if (filter.skyBlockMusic() && SoundIds.isSkyBlockMusic(row.entry().id())) {
            return true;
        }
        return !filter.categories().isEmpty() && row.inAnyCategory(filter.categories());
    }

    /**
     * What the list was built for; compared each frame to decide whether to rebuild it.
     */
    private record ListFilter(SoundView view, SoundSort sort, SoundMode mode, String query,
                              Set<SoundSource> categories, boolean skyBlockMusic) {
    }

    private sealed interface CategoryOption {
        SkyBlockMusic SKYBLOCK_MUSIC = new SkyBlockMusic();

        record SkyBlockMusic() implements CategoryOption {
        }

        record Source(SoundSource source) implements CategoryOption {
        }
    }

    /**
     * Resumes sounds a pausing screen paused, e.g. the settings screen opened from here. Vanilla resumes
     * them only once every screen is closed, but this menu keeps the game running, so without this a
     * minecart or other playing sound would stay silent until the menu closes.
     */
    @Override
    public void added() {
        super.added();
        Minecraft.getInstance().getSoundManager().resume();
        WelcomeNotice.menuOpened();
    }

    /**
     * A test sound shouldn't outlive the menu (e.g. a music track).
     */
    @Override
    public void removed() {
        SoundPreview.stop();
        super.removed();
    }

    /**
     * Keeps the game running so sounds keep playing (and keep being recorded) while the menu is open.
     */
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
