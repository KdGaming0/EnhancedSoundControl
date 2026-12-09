package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.daqem.uilib.gui.AbstractScreen;
import com.daqem.uilib.gui.widget.ButtonWidget;
import com.daqem.uilib.gui.widget.EditBoxWidget;
import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.CatalogEntry;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.SoundCatalog;
import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig;
import com.github.kdgaming0.enhancedsoundcontrol.heard.HeardSound;
import com.github.kdgaming0.enhancedsoundcontrol.heard.PlayDescription;
import com.github.kdgaming0.enhancedsoundcontrol.playback.SoundPreview;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundMode;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundScope;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundSettings;
import com.github.kdgaming0.enhancedsoundcontrol.ui.Dropdown;
import eu.midnightdust.lib.config.MidnightConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.stream.Stream;

import static com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl.PLAY_LOG;
import static com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl.SOUND_SETTINGS;

/**
 * The sound menu: one screen with the sound list on the left and the selected sound on the right.
 * Opened through {@link SoundMenu#requestOpen()}.
 */
public class SoundMenuScreen extends AbstractScreen {

    private static final int MARGIN = 8;
    private static final int GAP = 4;
    private static final int TITLE_Y = 12;
    private static final int HEADER_Y = 3;
    private static final int MODE_BUTTON_WIDTH = 90;
    private static final int SETTINGS_BUTTON_WIDTH = 60;
    private static final int TABS_TOP = HEADER_Y + 20 + GAP;
    private static final int MAX_TAB_WIDTH = 80;
    private static final int RESET_ALL_WIDTH = 70;
    private static final int BUTTON_HEIGHT = 20;
    private static final int FILTER_TOP = TABS_TOP + ViewTabButton.HEIGHT + GAP;
    private static final int FILTER_HEIGHT = 16;
    private static final int CATEGORY_DROPDOWN_WIDTH = 90;
    private static final int SORT_DROPDOWN_WIDTH = 80;
    private static final int SEARCH_MAX_LENGTH = 64;
    private static final int NO_MOUSE = -10_000;
    private static final long PLAY_REFRESH_MS = 1000;

    private static final int TITLE_COLOR = 0xFFFFFFFF;
    private static final int MUTED_COLOR = 0xFF808080;
    private static final int PANEL_COLOR = 0x80000000;

    private final SoundCatalog catalog;
    private final SoundMenuState state = new SoundMenuState();

    private SoundListWidget list;
    private SoundDetailPanel detail;
    private boolean builtOnSkyBlock;
    private ButtonWidget resetAll;
    private final List<Dropdown<?>> dropdowns = new ArrayList<>();
    private List<SoundRow> allRows = List.of();
    private ListFilter shownFilter;
    private SoundSettings shownSettings;
    private int shownLogVersion;
    private long shownPlaysAt;

    private SoundSettings summarySettings;
    private SoundMode summaryMode;
    private final Map<Identifier, String> summaries = new HashMap<>();

    public SoundMenuScreen() {
        super(Component.translatable("enhancedsoundcontrol.menu.title"));
        EnhancedSoundControl.SOUND_FINDER.stop(); // back in the menu: the markers have done their job
        this.catalog = SoundCatalog.build(Minecraft.getInstance().getSoundManager(),
                EnhancedSoundControl.PLAY_LOG::heardCategories);
    }

    @Override
    protected void init() {
        int columnWidth = (this.width - 3 * MARGIN) / 2;
        int listTop = FILTER_TOP + FILTER_HEIGHT + GAP;
        int listHeight = this.height - listTop - MARGIN;
        double previousScroll = this.list != null ? this.list.scrollAmount() : 0;
        dropdowns.clear();

        addHeaderButtons();
        addViewTabs(columnWidth, listTop, listHeight);

        this.resetAll = new ButtonWidget(MARGIN + columnWidth - RESET_ALL_WIDTH,
                TABS_TOP + (ViewTabButton.HEIGHT - BUTTON_HEIGHT) / 2, RESET_ALL_WIDTH, BUTTON_HEIGHT,
                Component.translatable("enhancedsoundcontrol.menu.reset_all"), button -> confirmResetAll());
        addWidget(resetAll);

        int dropdownCap = (columnWidth - 2 * GAP) / 4;
        int sortWidth = Math.min(SORT_DROPDOWN_WIDTH, dropdownCap);
        int categoryWidth = Math.min(CATEGORY_DROPDOWN_WIDTH, dropdownCap);
        int searchWidth = columnWidth - sortWidth - categoryWidth - 2 * GAP;
        EditBoxWidget search = new EditBoxWidget(this.font, MARGIN, FILTER_TOP, searchWidth, FILTER_HEIGHT,
                Component.translatable("enhancedsoundcontrol.menu.search"));
        search.setMaxLength(SEARCH_MAX_LENGTH);
        search.setHint(Component.translatable("enhancedsoundcontrol.menu.search.hint")
                .withStyle(EditBox.SEARCH_HINT_STYLE));
        search.setValue(state.query());
        search.setResponder(state::setQuery);
        addWidget(search);

        Dropdown<SoundSort> sort = Dropdown.<SoundSort>builder(Component.translatable("enhancedsoundcontrol.menu.sort"))
                .options(List.of(SoundSort.values()), SoundMenuScreen::sortName)
                .selected(option -> state.sort() == option)
                .onPick(state::setSort)
                .summary(() -> sortName(state.sort()))
                .build(MARGIN + searchWidth + GAP, FILTER_TOP, sortWidth);
        addWidget(sort);
        dropdowns.add(sort);

        Dropdown<SoundSource> categories = Dropdown.<SoundSource>builder(
                        Component.translatable("enhancedsoundcontrol.menu.category"))
                .options(List.of(SoundSource.values()), SoundMenuScreen::categoryName)
                .selected(category -> state.categories().contains(category))
                .onPick(state::toggleCategory)
                .clearOption(Component.translatable("enhancedsoundcontrol.menu.category.all"), state::clearCategories)
                .summary(this::categorySummary)
                .multiSelect()
                .build(MARGIN + searchWidth + GAP + sortWidth + GAP, FILTER_TOP, categoryWidth);
        addWidget(categories);
        dropdowns.add(categories);

        this.list = new SoundListWidget(columnWidth, listHeight, entry -> state.select(entry.id()));
        this.list.setX(MARGIN);
        this.list.setY(listTop);
        addWidget(this.list);

        List<SoundRow> rows = new ArrayList<>(catalog.size());
        for (CatalogEntry entry : catalog.entries()) {
            rows.add(newRow(entry, null));
        }
        this.allRows = rows;
        this.shownFilter = null;
        refreshList(NO_MOUSE, NO_MOUSE);
        this.list.setScrollAmount(previousScroll);

        this.builtOnSkyBlock = EnhancedSoundControl.ISLANDS.onSkyBlock();
        if (!builtOnSkyBlock) {
            state.setScope(SoundScope.EVERYWHERE); // islands can't be picked off SkyBlock
        }
        this.detail = new SoundDetailPanel(2 * MARGIN + columnWidth, TABS_TOP, columnWidth,
                this.height - TABS_TOP - MARGIN, state, catalog, builtOnSkyBlock);
        addComponent(this.detail);
        if (detail.editingDropdown() != null) {
            dropdowns.add(detail.editingDropdown());
        }

        setInitialFocus(search);

        super.init();
    }

    private void addHeaderButtons() {
        int settingsX = this.width - MARGIN - SETTINGS_BUTTON_WIDTH;
        addWidget(new ButtonWidget(settingsX, HEADER_Y, SETTINGS_BUTTON_WIDTH, BUTTON_HEIGHT,
                Component.translatable("enhancedsoundcontrol.menu.settings"),
                button -> Minecraft.getInstance().gui.setScreen(
                        MidnightConfig.getScreen(this, EnhancedSoundControl.MOD_ID))));

        ButtonWidget modeButton = new ButtonWidget(settingsX - GAP - MODE_BUTTON_WIDTH, HEADER_Y, MODE_BUTTON_WIDTH,
                BUTTON_HEIGHT, modeLabel(), button -> {
            ModConfig.setActiveMode(state.mode() == SoundMode.NORMAL ? SoundMode.SILENT : SoundMode.NORMAL);
            button.setMessage(modeLabel());
        });
        modeButton.setTooltip(Tooltip.create(Component.translatable("enhancedsoundcontrol.menu.mode.tooltip")));
        addWidget(modeButton);
    }

    private Component modeLabel() {
        return Component.translatable("enhancedsoundcontrol.menu.mode", modeName(state.mode()));
    }

    /**
     * Vanilla tab buttons with a vanilla {@link TabManager} deciding which is selected. The tabs have no
     * content of their own, so the manager's add/remove callbacks do nothing; selecting a tab sets the view.
     */
    private void addViewTabs(int columnWidth, int listTop, int listHeight) {
        TabManager tabManager = new TabManager(widget -> {
        }, widget -> {
        }, tab -> state.setView(((ViewTabButton.ViewTab) tab).view()), tab -> {
        });
        tabManager.setTabArea(new ScreenRectangle(MARGIN, listTop, columnWidth, listHeight));

        // The tabs share the row with Reset all.
        int tabWidth = Math.min(MAX_TAB_WIDTH, (columnWidth - RESET_ALL_WIDTH - GAP) / SoundView.values().length);
        int tabX = MARGIN;
        for (SoundView view : SoundView.values()) {
            ViewTabButton.ViewTab tab = new ViewTabButton.ViewTab(view, () -> viewLabel(view));
            addWidget(new ViewTabButton(tabManager, tab, tabX, TABS_TOP, tabWidth));
            if (view == state.view()) {
                tabManager.setCurrentTab(tab, false);
            }
            tabX += tabWidth;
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
        return Component.translatable("enhancedsoundcontrol.menu.sort." + sort.name().toLowerCase(Locale.ROOT));
    }

    private SoundRow newRow(CatalogEntry entry, @Nullable Runnable reset) {
        Identifier id = entry.id();
        return new SoundRow(entry, list.rowWidth(), () -> id.equals(state.selected()), () -> summaryOf(id),
                () -> showsHeard() ? heardSummary(id) : "", reset);
    }

    /**
     * Rows say when and where a sound was heard in Recent, and whenever the order depends on it.
     */
    private boolean showsHeard() {
        return state.view() == SoundView.RECENT || state.sort().usesPlays();
    }

    private static String heardSummary(Identifier id) {
        HeardSound heard = PLAY_LOG.heard(id);
        return heard == null ? "" : PlayDescription.summarize(heard, Minecraft.getInstance().player, Util.getMillis());
    }

    /**
     * Recent view rows, one per sound heard this session. Their categories are the ones actually heard,
     * which may be newer than the catalog's (built when the menu opened).
     */
    private List<SoundRow> recentRows() {
        return PLAY_LOG.heardSounds().stream()
                .map(heard -> {
                    CatalogEntry known = catalog.entryFor(heard.id());
                    return newRow(new CatalogEntry(known.id(), known.name(), heard.categories()), null);
                })
                .toList();
    }

    /**
     * A row's summary, cached until the settings or the mode change.
     */
    private String summaryOf(Identifier id) {
        SoundSettings settings = SOUND_SETTINGS.snapshot();
        if (settings != summarySettings || state.mode() != summaryMode) {
            summarySettings = settings;
            summaryMode = state.mode();
            summaries.clear();
        }
        return summaries.computeIfAbsent(id, sound -> SoundSummary.of(settings.entry(summaryMode, sound), summaryMode));
    }

    private Component viewLabel(SoundView view) {
        return switch (view) {
            case RECENT -> Component.translatable("enhancedsoundcontrol.menu.view.recent");
            case ALL -> Component.translatable("enhancedsoundcontrol.menu.view.all");
            case EDITED -> Component.translatable("enhancedsoundcontrol.menu.view.edited",
                    SOUND_SETTINGS.edited(state.mode()).size());
        };
    }

    /**
     * Edited view rows, built fresh from the store; each has a reset button.
     */
    private List<SoundRow> editedRows() {
        SoundMode mode = state.mode();
        return SOUND_SETTINGS.edited(mode).keySet().stream()
                .map(catalog::entryFor)
                .map(entry -> newRow(entry, () -> SOUND_SETTINGS.resetSound(mode, entry.id())))
                .toList();
    }

    private static Component categoryName(SoundSource category) {
        return Component.translatable("enhancedsoundcontrol.menu.category." + category.getName());
    }

    /**
     * "All categories", one name, two names, or "3 categories".
     */
    private Component categorySummary() {
        Set<SoundSource> picked = state.categories();
        if (picked.isEmpty()) {
            return Component.translatable("enhancedsoundcontrol.menu.category.all");
        }
        if (picked.size() > 2) {
            return Component.translatable("enhancedsoundcontrol.menu.category.count", picked.size());
        }
        List<SoundSource> ordered = Stream.of(SoundSource.values()).filter(picked::contains).toList();
        Component first = categoryName(ordered.getFirst());
        return ordered.size() == 1 ? first
                : Component.translatable("enhancedsoundcontrol.menu.category.pair", first, categoryName(ordered.get(1)));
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
        ListFilter filter = new ListFilter(state.view(), state.sort(), state.mode(), state.query(),
                Set.copyOf(state.categories()));
        boolean followsSettings = filter.view() == SoundView.EDITED || filter.sort().usesSettings();
        boolean followsPlays = filter.view() == SoundView.RECENT || filter.sort().usesPlays();
        SoundSettings settings = followsSettings ? SOUND_SETTINGS.snapshot() : null;
        int logVersion = followsPlays ? PLAY_LOG.version() : 0;
        boolean filterChanged = !filter.equals(shownFilter);
        long now = Util.getMillis();
        boolean newPlays = logVersion != shownLogVersion && now - shownPlaysAt >= PLAY_REFRESH_MS;
        if (!filterChanged && settings == shownSettings
                && (!newPlays || list.isMouseOver(mouseX, mouseY))) {
            return;
        }
        boolean firstBuild = shownFilter == null;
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
        Comparator<CatalogEntry> order = filter.sort().comparator(PLAY_LOG,
                SOUND_SETTINGS.edited(filter.mode()).keySet(), Minecraft.getInstance().player);
        list.setRows(source.stream()
                .filter(row -> row.inAnyCategory(filter.categories()) && row.matches(search))
                .sorted(Comparator.comparing(SoundRow::entry, order))
                .toList());
        list.setScrollAmount(filterChanged && !firstBuild ? 0 : list.scrollAmount());
    }

    private Component emptyListMessage() {
        if (state.view() == SoundView.RECENT && PLAY_LOG.heardSounds().isEmpty()) {
            return Component.translatable("enhancedsoundcontrol.menu.list.none_heard");
        }
        if (state.view() == SoundView.EDITED && SOUND_SETTINGS.edited(state.mode()).isEmpty()) {
            return Component.translatable("enhancedsoundcontrol.menu.list.none_edited");
        }
        return Component.translatable("enhancedsoundcontrol.menu.list.no_match");
    }

    @Override
    public void extractBackground(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        fillPanel(graphics, list.getX(), list.getY(), list.getWidth(), list.getHeight());
        fillPanel(graphics, detail.getTotalX(), detail.getTotalY(), detail.getWidth(), detail.getHeight());
    }

    private static void fillPanel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, PANEL_COLOR);
    }

    @Override
    public void extractRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (EnhancedSoundControl.ISLANDS.onSkyBlock() != builtOnSkyBlock) {
            rebuildWidgets();
        }
        refreshList(mouseX, mouseY);
        resetAll.visible = state.view() == SoundView.EDITED && !SOUND_SETTINGS.edited(state.mode()).isEmpty();

        boolean overPopup = dropdowns.stream().anyMatch(dropdown -> dropdown.isOverPopup(mouseX, mouseY));
        int shownMouseX = overPopup ? NO_MOUSE : mouseX;
        int shownMouseY = overPopup ? NO_MOUSE : mouseY;
        super.extractRenderState(graphics, shownMouseX, shownMouseY, partialTick);

        graphics.centeredText(this.font, this.title, this.width / 2, TITLE_Y, TITLE_COLOR);
        if (list.isEmpty()) {
            graphics.centeredText(this.font, emptyListMessage(),
                    list.getX() + list.getWidth() / 2, list.getY() + MARGIN, MUTED_COLOR);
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
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(@NotNull MouseButtonEvent event, boolean doubleClick) {
        for (Dropdown<?> dropdown : dropdowns) {
            if (dropdown.isOpen() && !dropdown.isMouseOver(event.x(), event.y())) {
                dropdown.close();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    /**
     * What the list was built for; compared each frame to decide whether to rebuild it.
     */
    private record ListFilter(SoundView view, SoundSort sort, SoundMode mode, String query,
                              Set<SoundSource> categories) {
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
