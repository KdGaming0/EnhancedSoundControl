package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.CatalogEntry;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.SoundCatalog;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.SoundIds;
import com.github.kdgaming0.enhancedsoundcontrol.heard.HeardSound;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundEntry;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundMode;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundScope;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundSettings;
import com.github.kdgaming0.enhancedui.UiDraw;
import com.github.kdgaming0.enhancedui.UiText;
import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.UiTheme.Colors;
import com.github.kdgaming0.enhancedui.layout.UiVirtualList;
import com.github.kdgaming0.enhancedui.popup.UiPopupMenu.Item;
import com.github.kdgaming0.enhancedui.widget.UiButton;
import com.github.kdgaming0.enhancedui.widget.UiButton.Variant;
import com.github.kdgaming0.enhancedui.widget.UiSegmentedControl;
import com.github.kdgaming0.enhancedui.widget.UiSegmentedControl.Segment;
import com.github.kdgaming0.enhancedui.widget.UiTextField;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl.PLAY_LOG;
import static com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl.SOUND_SETTINGS;
import static com.github.kdgaming0.enhancedsoundcontrol.menu.SoundMenuScreen.THEME;
import static com.github.kdgaming0.enhancedsoundcontrol.menu.SoundMenuScreen.text;
import static com.github.kdgaming0.enhancedsoundcontrol.menu.SoundMenuScreen.widest;

/**
 * The left card: which sounds to show (view, search, sort and categories), and the list of them.
 *
 * <p>It outlives the widgets, which are made again after every change. What the list shows is only worked out
 * again when something it depends on is different.
 */
final class SoundListCard implements UiVirtualList.Rows<SoundRow> {

    private static final Component TITLE = text("list.title");
    private static final Component SILENT_TITLE = text("list.title.silent");
    private static final int PADDING = 5;
    private static final int TITLE_H = 16;
    private static final int LINE_H = 10;
    private static final int GAP = UiTheme.GAP;
    private static final int CONTROL_H = UiTheme.CONTROL_H;
    private static final int MAX_VIEWS_W = 210;
    /**
     * With less space than this for the search field, the dropdowns get a row of their own.
     */
    private static final int MIN_SEARCH_W = 100;
    private static final int SEARCH_MAX_LENGTH = 64;
    /**
     * What a dropdown needs besides its text.
     */
    private static final int DROPDOWN_EXTRA_W = -UiButton.dropdownTextWidth(0);
    private static final long PLAY_REFRESH_MS = 1000;

    private final SoundMenuScreen screen;
    private final SoundMenuState state;
    private final SoundCatalog catalog;
    private final Font font;
    /**
     * Unlike the other widgets this one is kept, so that typing goes on as it was when they are made again.
     */
    private final UiTextField search;

    private int x;
    private int y;
    private int w;
    private int maxListH;
    private UiVirtualList<SoundRow> list;
    private UiButton categories;

    private final Map<Identifier, SoundRow> rows = new HashMap<>();
    private @Nullable List<SoundRow> allRows;
    private List<SoundRow> shownRows = List.of();
    /**
     * Shown instead of the rows when there are none.
     */
    private List<FormattedCharSequence> emptyLines = List.of();
    private @Nullable Filter shownFilter;
    private @Nullable SoundSettings shownSettings;
    private int shownLogVersion;
    private long shownPlaysAt;
    /**
     * What each view was last filtered by, see {@link #startAtTopIfFiltered}.
     */
    private final Map<SoundView, Filter> filterOfView = new EnumMap<>(SoundView.class);

    private final Map<Identifier, Component> summaries = new HashMap<>();
    private @Nullable SoundSettings summarySettings;
    private @Nullable SoundMode summaryMode;
    private @Nullable SoundScope summaryIsland;

    private final UiText title = new UiText(CommonComponents.EMPTY);
    private final UiText info = new UiText(CommonComponents.EMPTY);

    /**
     * What the list was last worked out for.
     */
    private record Filter(SoundView view, SoundSort sort, SoundMode mode, String query, Set<SoundSource> categories,
                          boolean skyBlockMusic) {

        boolean matchesCategories(CatalogEntry entry) {
            return (categories.isEmpty() && !skyBlockMusic)
                    || (skyBlockMusic && SoundIds.isSkyBlockMusic(entry.id()))
                    || !Collections.disjoint(categories, entry.categories());
        }
    }

    SoundListCard(SoundMenuScreen screen, SoundMenuState state, SoundCatalog catalog, Font font) {
        this.screen = screen;
        this.state = state;
        this.catalog = catalog;
        this.font = font;
        this.search = new UiTextField(0, 0, 0, CONTROL_H, text("search"), text("search.hint"), true);
        search.setMaxLength(SEARCH_MAX_LENGTH);
        search.setResponder(state::setQuery);
    }

    UiTextField search() {
        return search;
    }

    /**
     * Makes the rows again, since a setting for how ids are shown can have changed.
     */
    void forgetRows() {
        rows.clear();
        allRows = null;
        shownFilter = null;
    }

    // Widgets

    /**
     * The card is only {@code maxH} high if there are enough sounds to fill it.
     */
    void build(int cardX, int cardY, int cardW, int maxH) {
        x = cardX;
        y = cardY;
        w = cardW;
        int innerX = x + PADDING;
        int innerW = w - 2 * PADDING;
        int top = y + TITLE_H;
        buildViews(innerX, top, innerW);
        top += CONTROL_H + GAP;
        top = buildFilters(innerX, top, innerW);
        maxListH = y + maxH - PADDING - top;
        list = new UiVirtualList<>(innerX, top, innerW + 2, maxListH, SoundRow.HEIGHT, TITLE, this);
        update(false);
        showRows();
        screen.addArea("list_" + state.view(), list);
    }

    private void showRows() {
        emptyLines = shownRows.isEmpty() ? font.split(emptyMessage(), w - 2 * PADDING - 2) : List.of();
        int needed = shownRows.isEmpty() ? PADDING + emptyLines.size() * LINE_H : shownRows.size() * SoundRow.HEIGHT;
        list.setHeight(Math.min(needed, maxListH));
        list.setEntries(shownRows);
    }

    /**
     * After the list was scrolled to where it was.
     */
    void onBuilt() {
        startAtTopIfFiltered();
    }

    /**
     * Scrolls to the top if this view shows something else than the last time.
     */
    private void startAtTopIfFiltered() {
        Filter before = filterOfView.put(state.view(), shownFilter);
        if (before != null && !before.equals(shownFilter)) {
            list.setScrollAmount(0);
        }
    }

    private void buildViews(int innerX, int top, int innerW) {
        List<Segment> views = Arrays.stream(SoundView.values())
                .map(view -> new Segment(text("view." + view.name().toLowerCase(Locale.ROOT))))
                .toList();
        int viewsMinW = views.stream().mapToInt(view -> UiButton.widthFor(font, view.text())).sum();
        Component resetName = text("reset_all");
        int resetW = UiButton.widthFor(font, resetName);
        boolean iconOnly = innerW - resetW - GAP < viewsMinW;
        if (iconOnly) {
            resetW = CONTROL_H;
        }
        screen.add("view", new UiSegmentedControl(THEME, innerX, top, Math.min(MAX_VIEWS_W, innerW - resetW - GAP),
                CONTROL_H, text("view"), views, state.view().ordinal(),
                index -> screen.edit(() -> state.setView(SoundView.values()[index]))));
        UiButton reset = new UiButton(THEME, Variant.DANGER, innerX + innerW - resetW, top, resetW, CONTROL_H,
                resetName, screen::confirmResetAll);
        if (iconOnly) {
            reset.withIcon(THEME.icon("reset"));
        }
        reset.setTooltip(Tooltip.create(text("reset_all.tooltip")));
        reset.activeWhen(() -> !SOUND_SETTINGS.edited(state.mode()).isEmpty());
        screen.add("reset_all", reset);
    }

    /**
     * Returns where the list starts.
     */
    private int buildFilters(int innerX, int top, int innerW) {
        int sortW = DROPDOWN_EXTRA_W + widest(font, Arrays.stream(SoundSort.values()).map(SoundListCard::sortName));
        int categoriesW = DROPDOWN_EXTRA_W + widest(font, Stream.concat(Stream.of(text("category.all")),
                Arrays.stream(SoundSource.values()).map(SoundListCard::categoryName)));
        boolean oneRow = innerW - sortW - categoriesW - 2 * GAP >= MIN_SEARCH_W;
        int searchW = oneRow ? innerW - sortW - categoriesW - 2 * GAP : innerW;

        search.setRectangle(searchW, CONTROL_H, innerX, top);
        search.setCursorPosition(search.getCursorPosition()); // Keeps it in view if there is less space now
        screen.add("search", search);

        int sortX = innerX + searchW + GAP;
        if (!oneRow) {
            top += CONTROL_H + GAP;
            sortX = innerX;
            sortW = (innerW - GAP) / 2;
            categoriesW = innerW - GAP - sortW;
        }
        dropdown("sort", sortName(state.sort()), sortX, top, sortW,
                button -> screen.openMenu(button, sortItems()));
        categories = dropdown("categories", categoriesSummary(), sortX + sortW + GAP, top, categoriesW,
                button -> screen.openChecklist(button, this::categoryItems));
        return top + CONTROL_H + GAP;
    }

    private UiButton dropdown(String key, Component current, int buttonX, int top, int width,
                              Consumer<UiButton> open) {
        UiButton[] button = new UiButton[1]; // The popup is placed at the button that opens it
        button[0] = new UiButton(THEME, Variant.NEUTRAL, buttonX, top, width, CONTROL_H, current,
                () -> open.accept(button[0])).asDropdown();
        button[0].setTooltip(Tooltip.create(text(key + ".tooltip")));
        return screen.add(key, button[0]);
    }

    private static Component sortName(SoundSort sort) {
        return text("sort." + sort.name().toLowerCase(Locale.ROOT));
    }

    private List<Item> sortItems() {
        return Arrays.stream(SoundSort.values())
                .map(sort -> Item.option(sortName(sort), sort == state.sort(),
                        () -> screen.edit(() -> state.setSort(sort))))
                .toList();
    }

    static Component categoryName(SoundSource category) {
        return text("category." + category.getName());
    }

    /**
     * Asked for again after each click, when the button has something else to say too. SkyBlock music is not one
     * of Minecraft's categories, and only offered on SkyBlock.
     */
    private List<Item> categoryItems() {
        categories.setMessage(categoriesSummary());
        Set<SoundSource> picked = state.categories();
        List<Item> items = new ArrayList<>();
        items.add(Item.check(text("category.all"), picked.isEmpty() && !state.skyBlockMusic(),
                state::clearCategories));
        if (screen.isOnSkyBlock()) {
            items.add(Item.check(text("category.skyblock_music"), state.skyBlockMusic(), state::toggleSkyBlockMusic));
        }
        for (SoundSource category : SoundSource.values()) {
            items.add(Item.check(categoryName(category), picked.contains(category),
                    () -> state.toggleCategory(category)));
        }
        items.set(1, items.get(1).withDivider());
        return items;
    }

    private Component categoriesSummary() {
        List<Component> names = new ArrayList<>();
        if (state.skyBlockMusic()) {
            names.add(text("category.skyblock_music"));
        }
        state.categories().forEach(category -> names.add(categoryName(category)));
        return SoundMenuScreen.pickedSummary(names, text("category.all"), "category.count");
    }

    // What the list shows

    /**
     * Works out the rows again if they are out of date, and returns whether they were. New plays only count while
     * {@code takePlays}, and at most once a second.
     */
    private boolean update(boolean takePlays) {
        Filter filter = new Filter(state.view(), state.sort(), state.mode(), state.query(), state.categories(),
                state.skyBlockMusic());
        boolean followsSettings = filter.view() == SoundView.EDITED || filter.sort().usesSettings();
        boolean followsPlays = filter.view() == SoundView.RECENT || filter.sort().usesPlays();
        SoundSettings settings = followsSettings ? SOUND_SETTINGS.snapshot() : null;
        int logVersion = followsPlays ? PLAY_LOG.version() : 0;
        long now = Util.getMillis();
        boolean newPlays = takePlays && logVersion != shownLogVersion && now - shownPlaysAt >= PLAY_REFRESH_MS;
        if (filter.equals(shownFilter) && settings == shownSettings && !newPlays) {
            return false;
        }
        shownFilter = filter;
        shownSettings = settings;
        shownLogVersion = logVersion;
        shownPlaysAt = now;
        shownRows = filtered(filter);
        return true;
    }

    private List<SoundRow> filtered(Filter filter) {
        List<SoundRow> source = switch (filter.view()) {
            case RECENT -> recentRows();
            case ALL -> allRows();
            case EDITED -> editedRows(filter.mode());
        };
        SoundSearch words = SoundSearch.parse(filter.query());
        List<SoundRow> result = new ArrayList<>(source.size());
        for (SoundRow row : source) {
            if (filter.matchesCategories(row.entry()) && (words.isEmpty() || row.matches(words))) {
                result.add(row);
            }
        }
        if (filter.view() != SoundView.ALL || filter.sort() != SoundSort.NAME) { // Those are in order already
            Comparator<CatalogEntry> order = filter.sort().comparator(PLAY_LOG,
                    SOUND_SETTINGS.edited(filter.mode()).keySet(), Minecraft.getInstance().player);
            result.sort((a, b) -> order.compare(a.entry(), b.entry()));
        }
        return result;
    }

    /**
     * Keeps a row while its categories stay the same, since it remembers how its texts fit.
     */
    private SoundRow rowOf(CatalogEntry entry) {
        SoundRow existing = rows.get(entry.id());
        if (existing != null && existing.entry().categories().equals(entry.categories())) {
            return existing;
        }
        SoundRow row = new SoundRow(entry);
        rows.put(entry.id(), row);
        return row;
    }

    private List<SoundRow> allRows() {
        if (allRows == null) {
            allRows = catalog.entries().stream().map(this::rowOf).toList();
        }
        return allRows;
    }

    /**
     * With the categories they were heard in, which can be newer than those of the catalog.
     */
    private List<SoundRow> recentRows() {
        List<SoundRow> result = new ArrayList<>();
        for (HeardSound heard : PLAY_LOG.heardSounds()) {
            CatalogEntry known = catalog.entryFor(heard.id());
            result.add(rowOf(new CatalogEntry(known.id(), known.name(), Set.copyOf(heard.categories()),
                    known.plainName())));
        }
        return result;
    }

    private List<SoundRow> editedRows(SoundMode mode) {
        return SOUND_SETTINGS.edited(mode).keySet().stream().map(catalog::entryFor).map(this::rowOf).toList();
    }

    /**
     * What was changed about a sound, kept until the settings, the mode or the current island change.
     */
    private Component summaryOf(Identifier sound) {
        SoundSettings settings = SOUND_SETTINGS.snapshot();
        SoundMode mode = state.mode();
        SoundScope island = EnhancedSoundControl.ISLANDS.currentIsland();
        if (settings != summarySettings || mode != summaryMode || !Objects.equals(island, summaryIsland)) {
            summarySettings = settings;
            summaryMode = mode;
            summaryIsland = island;
            summaries.clear();
        }
        SoundEntry entry = settings.entry(mode, sound);
        return entry.isEmpty() ? CommonComponents.EMPTY
                : summaries.computeIfAbsent(sound, _ -> SoundSummary.of(entry, mode, island));
    }

    // Drawing

    /**
     * New plays are held back while the mouse is over the list, so nothing moves away just as it is clicked.
     */
    void renderBehind(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (update(!list.isMouseOver(mouseX, mouseY))) {
            showRows();
            startAtTopIfFiltered();
        }
        UiDraw.sprite(graphics, THEME.card(), x, y, w, list.getBottom() + PADDING - y);
        renderTitle(graphics);
        int lineY = list.getY() + PADDING;
        for (FormattedCharSequence line : emptyLines) {
            graphics.text(font, line, x + PADDING + 1, lineY, THEME.colors().textMuted(), THEME.colors().textShadow());
            lineY += LINE_H;
        }
    }

    /**
     * In Silent mode the title says so, since that mutes most of the game.
     */
    private void renderTitle(GuiGraphicsExtractor graphics) {
        Colors colors = THEME.colors();
        boolean silent = state.mode() == SoundMode.SILENT;
        int count = SOUND_SETTINGS.edited(state.mode()).size();
        info.set(count == 0 ? CommonComponents.EMPTY : text("list.edited_count", count));
        int left = x + PADDING + 1;
        int right = x + w - PADDING - 1;
        int infoW = info.fit(font, right - left).width();
        title.set(silent ? SILENT_TITLE : TITLE);
        title.fit(font, right - left - (infoW > 0 ? infoW + 2 * GAP : 0));
        THEME.drawText(graphics, font, title, left, y + PADDING, silent ? colors.textStrong() : colors.text());
        THEME.drawText(graphics, font, info, right - infoW, y + PADDING, colors.textMuted());
    }

    private Component emptyMessage() {
        if (state.view() == SoundView.RECENT && !PLAY_LOG.hasHeard()) {
            return text("list.none_heard");
        }
        if (state.view() == SoundView.EDITED && SOUND_SETTINGS.edited(state.mode()).isEmpty()) {
            return text("list.none_edited");
        }
        return text("list.no_match");
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, SoundRow row, int rowX, int rowY, int rowW, int rowH,
                       boolean hovered, int mouseX, int mouseY) {
        Identifier sound = row.entry().id();
        boolean overReset = hovered && isOverReset(mouseX - rowX);
        row.render(graphics, font, rowX, rowY, rowW, hovered, isSelected(row), summaryOf(sound), PLAY_LOG.heard(sound),
                canReset(), overReset);
        if (overReset) {
            boolean islands = !SOUND_SETTINGS.snapshot().entry(state.mode(), sound).islands().isEmpty();
            Component tip = text(islands ? "list.reset_sound.tooltip.islands" : "list.reset_sound.tooltip");
            screen.showTooltip(graphics, row.entry(), List.of(tip), mouseX, mouseY);
        } else if (hovered) {
            screen.showTooltip(graphics, row, row.cutTooltip(), mouseX, mouseY);
        }
    }

    // Input

    private boolean canReset() {
        return state.view() == SoundView.EDITED;
    }

    private boolean isOverReset(double xInRow) {
        return canReset() && xInRow >= list.rowWidth() - SoundRow.RESET_W;
    }

    @Override
    public void onPress(SoundRow row, double pressX, boolean doubleClick) {
        Identifier sound = row.entry().id();
        if (isOverReset(pressX)) {
            screen.change(() -> SOUND_SETTINGS.resetSound(state.mode(), sound));
        } else if (!isSelected(row)) {
            screen.edit(() -> state.select(sound));
        }
    }

    /**
     * Delete resets the selected row of Edited, since only the mouse can reach its reset icon. The row that takes its
     * place is selected, so the arrow keys go on from there.
     */
    boolean keyPressed(KeyEvent event) {
        if (event.key() != InputConstants.KEY_DELETE || !canReset() || !list.isFocused()) {
            return false;
        }
        List<SoundRow> shown = shownRows;
        for (int i = 0; i < shown.size(); i++) {
            if (isSelected(shown.get(i))) {
                Identifier sound = shown.get(i).entry().id();
                int next = i + 1 < shown.size() ? i + 1 : i - 1;
                list.scrollTo(i);
                screen.change(() -> {
                    SOUND_SETTINGS.resetSound(state.mode(), sound);
                    if (next >= 0) {
                        state.select(shown.get(next).entry().id());
                    }
                });
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean isSelected(SoundRow row) {
        return row.entry().id().equals(state.selected());
    }

    @Override
    public Component narration(SoundRow row) {
        Component name = row.entry().name();
        Component summary = summaryOf(row.entry().id());
        return canReset() ? CommonComponents.joinForNarration(name, summary, text("list.reset_sound.narration"))
                : CommonComponents.joinForNarration(name, summary);
    }
}
