package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.SoundCatalog;
import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig;
import com.github.kdgaming0.enhancedsoundcontrol.playback.SoundPreview;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundEntry;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundMode;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundSettings;
import com.github.kdgaming0.enhancedui.UiDraw;
import com.github.kdgaming0.enhancedui.UiHistory;
import com.github.kdgaming0.enhancedui.UiScreen;
import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.dialog.UiConfirm;
import com.github.kdgaming0.enhancedui.layout.UiSidebar;
import com.github.kdgaming0.enhancedui.layout.UiToolbar;
import com.github.kdgaming0.enhancedui.layout.UiToolbar.Side;
import com.github.kdgaming0.enhancedui.widget.UiButton.Variant;
import com.github.kdgaming0.enhancedui.widget.UiSegmentedControl;
import com.github.kdgaming0.enhancedui.widget.UiSegmentedControl.Segment;
import com.github.kdgaming0.enhancedui.widget.UiWidget;
import eu.midnightdust.lib.config.MidnightConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;

import static com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl.SOUND_SETTINGS;

/**
 * The sound menu: the list of sounds in the {@link SoundListCard} at the left, and the selected one in the cards of
 * {@link SoundDetail} at the right. Opened through {@link SoundMenu#requestOpen()}.
 *
 * <p>Every change applies and is saved right away, and can be undone until the menu closes.
 */
public final class SoundMenuScreen extends UiScreen {

    static final UiTheme THEME = new UiTheme(() -> ModConfig.menuTheme);

    private static final int MARGIN = UiToolbar.MARGIN;
    /**
     * Where the first card starts, in line with those of a {@link UiSidebar}.
     */
    private static final int CARDS_TOP = UiToolbar.HEIGHT + 2;
    private static final int MAX_DETAIL_W = 290;
    /**
     * Wider than this, "when" and "where" end up too far from the name they belong to.
     */
    private static final int MAX_LIST_W = 450;
    /**
     * On a bigger screen the menu stays this wide, in the middle.
     */
    private static final int MAX_MENU_W = MARGIN + MAX_LIST_W + UiTheme.GAP + MAX_DETAIL_W;
    private static final int MODE_PADDING = 8;
    private static final int UNDO_STEPS = 100;

    private final SoundMenuState state = new SoundMenuState();
    private final UiHistory<SoundSettings> history = new UiHistory<>(SOUND_SETTINGS.snapshot(), UNDO_STEPS);
    private final SoundListCard list;
    private final SoundDetail detail;

    private boolean onSkyBlock;
    private int menuX;
    private boolean titleFits;
    private @Nullable Object tooltipFor;
    private long tooltipSince;

    public SoundMenuScreen() {
        super(THEME, text("title"), null);
        EnhancedSoundControl.SOUND_FINDER.stop(); // Back in the menu: the markers have done their job.
        SoundCatalog catalog = SoundCatalog.build(Minecraft.getInstance().getSoundManager(),
                EnhancedSoundControl.PLAY_LOG::heardCategories);
        this.list = new SoundListCard(this, state, catalog, getFont());
        this.detail = new SoundDetail(this, state, catalog, getFont());
    }

    static Component text(String key, Object... args) {
        return Component.translatable("enhancedsoundcontrol.menu." + key, args);
    }

    /**
     * What a checklist's button says: {@code none}, one name, two names, or how many there are.
     */
    static Component pickedSummary(List<Component> names, Component none, String countKey) {
        return switch (names.size()) {
            case 0 -> none;
            case 1 -> names.getFirst();
            case 2 -> text("pair", names.get(0), names.get(1));
            default -> text(countKey, names.size());
        };
    }

    static int widest(Font font, Stream<Component> texts) {
        return texts.mapToInt(font::width).max().orElse(0);
    }

    /**
     * As it was when the widgets were made.
     */
    boolean isOnSkyBlock() {
        return onSkyBlock;
    }

    // Widgets

    @Override
    protected void build() {
        onSkyBlock = EnhancedSoundControl.ISLANDS.onSkyBlock();
        if (!onSkyBlock) {
            state.clearSkyBlockChoices();
        }
        int menuW = Math.min(width, MAX_MENU_W);
        menuX = (width - menuW) / 2;
        buildToolbar(menuW);
        int detailW = Math.min(Math.clamp(menuW * 2 / 5, UiSidebar.DEFAULT_W, MAX_DETAIL_W), menuW * 11 / 20);
        int detailX = menuX + menuW - detailW;
        int listX = menuX + MARGIN;
        list.build(listX, CARDS_TOP, detailX - UiTheme.GAP - listX, height - MARGIN - CARDS_TOP);
        detail.build(detailX, UiToolbar.HEIGHT, detailW, height - UiToolbar.HEIGHT);
    }

    private void buildToolbar(int menuW) {
        UiToolbar toolbar = new UiToolbar(this, menuX, menuW);
        toolbar.button(Side.RIGHT, "done", Variant.NEUTRAL, CommonComponents.GUI_DONE, 50, this::onClose);
        toolbar.gap(Side.RIGHT);
        toolbar.square(Side.RIGHT, "settings", text("settings"), this::openSettings).withIcon(THEME.icon("gear"));
        toolbar.theme(Side.RIGHT, () -> ModConfig.setMenuTheme(THEME.mode().next()));
        toolbar.gap(Side.RIGHT);
        toolbar.history(Side.RIGHT);
        toolbar.gap(Side.RIGHT);

        List<Segment> modes = Arrays.stream(SoundMode.values())
                .map(mode -> new Segment(modeName(mode), text("mode." + mode.id() + ".tooltip"), false))
                .toList();
        int modeW = Math.min(modes.size() * (widest(font, modes.stream().map(Segment::text)) + 2 * MODE_PADDING),
                toolbar.space());
        int modeX = toolbar.right() - modeW;
        add("mode", new UiSegmentedControl(THEME, modeX, MARGIN, modeW, UiTheme.LARGE_CONTROL_H, text("mode"), modes,
                state.mode().ordinal(), index -> edit(() -> ModConfig.setActiveMode(SoundMode.values()[index]))));
        titleFits = menuX + MARGIN + 2 + font.width(title) + MODE_PADDING <= modeX;
    }

    private static Component modeName(SoundMode mode) {
        return Component.translatable("enhancedsoundcontrol.mode." + mode.id());
    }

    @Override
    public @Nullable Component tip(String key) {
        return key.equals("settings") ? text("settings") : detail.tip(key);
    }

    @Override
    protected void onBuilt() {
        list.onBuilt();
    }

    /**
     * Only called when the menu opens, not when its widgets are made again.
     */
    @Override
    protected void setInitialFocus() {
        setInitialFocus(list.search());
    }

    /**
     * Makes the widgets again if they are out of date, but never while the mouse or an open list is using them.
     */
    @Override
    public void tick() {
        super.tick();
        if (!isDragging() && !isPopupOpen() && detail.isOutdated()) {
            refresh(true);
        }
    }

    // Changes

    @Override
    protected UiHistory<?> history() {
        return history;
    }

    /**
     * Makes a change to the sound settings that is one undo step.
     */
    void change(Runnable change) {
        edit(() -> {
            change.run();
            history.push(SOUND_SETTINGS.snapshot());
        });
    }

    /**
     * Makes a change that is part of a drag, which is one undo step as a whole.
     */
    void changeLive(Runnable change) {
        change.run();
        history.replaceCurrent(SOUND_SETTINGS.snapshot());
    }

    /**
     * Also switches to the mode the change was made in, since each has its own list.
     */
    @Override
    protected void onHistoryMoved() {
        SoundSettings before = SOUND_SETTINGS.snapshot();
        SoundSettings after = history.current();
        SOUND_SETTINGS.restore(after);
        if (before.profile(state.mode()).equals(after.profile(state.mode()))) {
            for (SoundMode mode : SoundMode.values()) {
                if (!before.profile(mode).equals(after.profile(mode))) {
                    ModConfig.setActiveMode(mode);
                }
            }
        }
    }

    /**
     * Asks in spite of Undo, since this removes a lot at once.
     */
    void confirmResetAll() {
        SoundMode mode = state.mode();
        Collection<SoundEntry> edited = SOUND_SETTINGS.edited(mode).values();
        boolean islands = edited.stream().anyMatch(entry -> !entry.islands().isEmpty());
        String message = "reset_all.message" + (edited.size() == 1 ? ".one" : "") + (islands ? ".islands" : "");
        minecraft.gui.setScreen(UiConfirm.danger(THEME, this, text("reset_all.title"),
                text(message, edited.size(), modeName(mode)),
                text("reset_all"), () -> change(() -> SOUND_SETTINGS.resetMode(mode))));
    }

    private void openSettings() {
        minecraft.gui.setScreen(MidnightConfig.getScreen(this, EnhancedSoundControl.MOD_ID));
    }

    // Drawing

    @Override
    protected void renderBehind(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (titleFits) {
            UiDraw.text(graphics, font, title, menuX + MARGIN + 2, UiDraw.textY(MARGIN, UiTheme.LARGE_CONTROL_H),
                    UiTheme.ON_DARK.textStrong());
        }
        list.renderBehind(graphics, mouseX, mouseY);
    }

    /**
     * Shows a tooltip for something that is not a widget, after the same delay as for those. Call this every frame
     * while the mouse is over {@code target}.
     */
    void showTooltip(GuiGraphicsExtractor graphics, Object target, List<Component> lines, int mouseX, int mouseY) {
        long now = Util.getMillis();
        if (target != tooltipFor) {
            tooltipFor = target;
            tooltipSince = now;
        }
        if (!lines.isEmpty() && now - tooltipSince >= UiWidget.TOOLTIP_DELAY.toMillis()) {
            graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
        }
    }

    // Input

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (closesMenu(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event) || list.keyPressed(event);
    }

    /**
     * The menu key closes the menu too, like a toggle. When the key is ordinary typing (S with no modifier,
     * Shift or AltGr) it types into a focused text box instead.
     */
    private boolean closesMenu(KeyEvent event) {
        return SoundMenu.isMenuKey(event)
                && !(ModConfig.modifierKey.typesText() && focusedWidget() instanceof EditBox);
    }

    /**
     * The search field has the focus from the start, so Esc closes the menu at once unless something was typed.
     */
    @Override
    protected void endTyping(KeyEvent event) {
        if (event.isEscape() && state.query().isEmpty()) {
            onClose();
        } else {
            super.endTyping(event);
        }
    }

    // Opening and closing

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
        list.forgetRows();
    }

    /**
     * A test sound shouldn't outlive the menu (e.g. a music track).
     */
    @Override
    public void removed() {
        SoundPreview.stop();
        super.removed();
    }
}
