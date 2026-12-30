package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.Platform;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.CatalogEntry;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.SoundCatalog;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.SoundIds;
import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig;
import com.github.kdgaming0.enhancedsoundcontrol.heard.HeardSound;
import com.github.kdgaming0.enhancedsoundcontrol.island.VisitedIslands;
import com.github.kdgaming0.enhancedsoundcontrol.playback.SoundPreview;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundMode;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundScope;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundSettings;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundTweak;
import com.github.kdgaming0.enhancedui.UiDraw;
import com.github.kdgaming0.enhancedui.UiText;
import com.github.kdgaming0.enhancedui.UiTexts;
import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.UiTheme.Colors;
import com.github.kdgaming0.enhancedui.layout.UiScrollArea;
import com.github.kdgaming0.enhancedui.layout.UiSidebar;
import com.github.kdgaming0.enhancedui.popup.UiPopupMenu.Item;
import com.github.kdgaming0.enhancedui.widget.UiButton;
import com.github.kdgaming0.enhancedui.widget.UiButton.Variant;
import com.github.kdgaming0.enhancedui.widget.UiSlider;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import java.util.stream.Stream;

import static com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl.PLAY_LOG;
import static com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl.SOUND_SETTINGS;
import static com.github.kdgaming0.enhancedsoundcontrol.menu.SoundMenuScreen.THEME;
import static com.github.kdgaming0.enhancedsoundcontrol.menu.SoundMenuScreen.text;

/**
 * The cards at the right, for the selected sound: what it is and where it was heard, its Volume and Frequency, and
 * on SkyBlock the islands with values of their own. With nothing selected they say what to do.
 *
 * <p>The cards are made again after a change, but never during a drag, so nothing moves under the mouse. What can
 * change at any time is drawn every frame instead, as a {@link Line}.
 */
final class SoundDetail {

    private static final int GAP = UiTheme.GAP;
    private static final int CONTROL_H = UiTheme.CONTROL_H;
    private static final int LINE_H = 11;
    private static final int LABEL_GAP = 8;
    private static final long FLASH_MS = 1500;
    private static final String REMOVE_KEY = "remove_";

    private static final Component COPY_ID = text("detail.copy_id");
    private static final Component TEST = text("detail.test");
    private static final Component PLAYING = text("detail.playing");
    private static final Component NOT_HEARD = text("detail.not_heard");
    private static final Component EVERYWHERE = text("detail.everywhere");

    private final SoundMenuScreen screen;
    private final SoundMenuState state;
    private final SoundCatalog catalog;
    private final Font font;

    private final List<Line> lines = new ArrayList<>();
    private Shown shown;
    private final HeardText heardText = new HeardText(true);
    /**
     * The islands to choose from, fixed while their list is open.
     */
    private List<String> islands = List.of();

    private @Nullable UiButton editingButton;
    private @Nullable UiButton copyButton;
    private @Nullable UiButton testButton;
    private long copiedUntil;
    private long playingUntil;

    /**
     * What the cards were made for.
     */
    private record Shown(@Nullable Identifier sound, SoundMode mode, SoundSettings settings, boolean heard,
                         boolean canShow, @Nullable SoundScope here, int visitedVersion) {
    }

    /**
     * One line of text that is asked for every frame. {@code y} is where it is when scrolled to the top.
     */
    private record Line(int x, int y, int w, UiText text, Supplier<Component> read, ToIntFunction<Colors> color) {
    }

    SoundDetail(SoundMenuScreen screen, SoundMenuState state, SoundCatalog catalog, Font font) {
        this.screen = screen;
        this.state = state;
        this.catalog = catalog;
        this.font = font;
        this.shown = current();
    }

    private Shown current() {
        Identifier sound = state.selected();
        HeardSound heard = sound != null ? PLAY_LOG.heard(sound) : null;
        boolean canShow = Minecraft.getInstance().player != null && EnhancedSoundControl.SOUND_FINDER.canShow(heard);
        return new Shown(sound, state.mode(), SOUND_SETTINGS.snapshot(), heard != null, canShow,
                EnhancedSoundControl.ISLANDS.currentIsland(), EnhancedSoundControl.VISITED_ISLANDS.version());
    }

    /**
     * Whether the cards have to be made again to show how things are now.
     */
    boolean isOutdated() {
        return !shown.equals(current());
    }

    // Cards

    void build(int x, int y, int w, int h) {
        Shown before = shown;
        shown = current();
        if (!Objects.equals(before.sound(), shown.sound())) {
            copiedUntil = 0;
            playingUntil = 0;
        }
        lines.clear();

        Identifier sound = shown.sound();
        UiScrollArea area = new Area(x, y, w, h);
        UiSidebar cards = new UiSidebar(screen, area);
        if (sound == null) {
            cards.beginCard(text("detail.none"), CommonComponents.EMPTY);
            cards.paragraph(text("detail.empty.hint"));
            cards.endCard();
        } else {
            buildSound(cards, area, sound);
            buildPlayback(cards, sound);
            if (screen.isOnSkyBlock()) {
                buildOverrides(cards, sound);
            }
        }
        cards.finish();
        screen.addArea("detail_" + sound, area);
    }

    private void buildSound(UiSidebar cards, UiScrollArea area, Identifier sound) {
        CatalogEntry entry = catalog.entryFor(sound);
        cards.beginCard();
        Component name = UiDraw.fitText(font, Component.literal(entry.plainName()), cards.w - 2);
        area.addText(name.getVisualOrderText(), cards.x + 1, cards.y, Colors::textStrong);
        cards.y += LINE_H;
        cards.divider();
        Component category = text("detail.category");
        Component id = text("detail.id");
        Component heard = text("detail.heard");
        Component where = text("detail.where");
        cards.setLabelWidth(labelWidth(category, id, heard, where));
        fact(cards, area, category, Component.literal(SoundRow.categoryLabel(entry.categories())));
        fact(cards, area, id, Component.literal(SoundIds.display(sound)));
        if (shown.heard()) {
            liveFact(cards, area, heard, () -> {
                HeardSound last = PLAY_LOG.heard(sound); // Null for a moment once it is forgotten
                return last != null ? heardText.when(last) : NOT_HEARD;
            });
            liveFact(cards, area, where, () -> {
                HeardSound last = PLAY_LOG.heard(sound);
                return last != null ? heardText.where(last) : CommonComponents.EMPTY;
            });
        } else {
            fact(cards, area, heard, NOT_HEARD);
        }
        cards.y += GAP;
        buildActions(cards);
        cards.endCard();
    }

    private int labelWidth(Component... labels) {
        return SoundMenuScreen.widest(font, Stream.of(labels)) + LABEL_GAP;
    }

    /**
     * A label and a text that never changes, on as many lines as it needs.
     */
    private void fact(UiSidebar cards, UiScrollArea area, Component label, Component value) {
        area.addText(label.getVisualOrderText(), cards.x + 1, cards.y, Colors::text);
        for (FormattedCharSequence line : font.split(value, cards.controlW())) {
            area.addText(line, cards.controlX(), cards.y, Colors::textStrong);
            cards.y += LINE_H;
        }
    }

    private void liveFact(UiSidebar cards, UiScrollArea area, Component label, Supplier<Component> read) {
        area.addText(label.getVisualOrderText(), cards.x + 1, cards.y, Colors::text);
        lines.add(new Line(cards.controlX(), cards.y, cards.controlW(), new UiText(CommonComponents.EMPTY), read,
                Colors::textStrong));
        cards.y += LINE_H;
    }

    /**
     * Side by side with the same space around each text, or Show in world below the others if it does not fit.
     */
    private void buildActions(UiSidebar cards) {
        Component show = text("detail.show_in_world");
        int copyW = Math.max(cards.widthFor(COPY_ID), cards.widthFor(UiTexts.COPIED));
        int testW = Math.max(cards.widthFor(TEST), cards.widthFor(PLAYING));
        int spare = cards.w - copyW - testW - cards.widthFor(show) - 2 * GAP;
        boolean oneRow = spare >= 0;
        if (oneRow) {
            copyW += spare / 3;
            testW += spare / 3;
        } else {
            copyW = (cards.w - GAP) / 2;
            testW = cards.w - GAP - copyW;
        }
        copyButton = cards.button(Variant.NEUTRAL, COPY_ID, cards.x, copyW, "copy", this::copyId);
        testButton = cards.button(Variant.NEUTRAL, TEST, cards.x + copyW + GAP, testW, "test", this::playTest);
        testButton.setSilent(); // A click would play over the sound being tested.
        int showX = cards.x;
        if (oneRow) {
            showX += copyW + testW + 2 * GAP;
        } else {
            cards.nextRow();
        }
        cards.button(Variant.NEUTRAL, show, showX, cards.x + cards.w - showX, "show", this::showInWorld)
                .active = shown.canShow();
        cards.nextRow();
    }

    private void buildPlayback(UiSidebar cards, Identifier sound) {
        cards.beginCard(text("detail.playback"), CommonComponents.EMPTY);
        Component editing = text("detail.editing");
        Component volume = text("detail.volume");
        Component frequency = text("detail.frequency");
        cards.setLabelWidth(screen.isOnSkyBlock() ? labelWidth(editing, volume, frequency)
                : labelWidth(volume, frequency));
        if (screen.isOnSkyBlock()) {
            islands = islandsFor(sound);
            cards.label(editing);
            editingButton = cards.checklist(editingSummary(), cards.controlX(), cards.controlW(), "editing",
                    this::islandItems);
            cards.nextRow();
            lines.add(new Line(cards.controlX(), cards.y, cards.controlW(), new UiText(CommonComponents.EMPTY),
                    () -> status(sound), Colors::textMuted));
            cards.y += LINE_H + GAP;
        }
        slider(cards, volume, "volume", SoundTweak.MAX_VOLUME, SoundTweak::volume,
                value -> SOUND_SETTINGS.setVolume(state.mode(), sound, scopes(), value),
                () -> SOUND_SETTINGS.resetVolume(state.mode(), sound, scopes()));
        slider(cards, frequency, "frequency", SoundTweak.MAX_FREQUENCY, SoundTweak::frequency,
                value -> SOUND_SETTINGS.setFrequency(state.mode(), sound, scopes(), value),
                () -> SOUND_SETTINGS.resetFrequency(state.mode(), sound, scopes()));
        int hidden = overridesOf(sound).size();
        if (!screen.isOnSkyBlock() && Platform.SKYBLOCK && hidden > 0) {
            cards.paragraph(text(hidden == 1 ? "detail.island_note.one" : "detail.island_note", hidden));
        }
        cards.endCard();
    }

    /**
     * A slider with its reset button, which is on while there is something to reset.
     */
    private void slider(UiSidebar cards, Component name, String key, int max, ToIntFunction<SoundTweak> field,
                        IntConsumer write, Runnable reset) {
        cards.label(name);
        int sliderW = cards.controlW() - CONTROL_H - GAP;
        cards.slider(name, cards.controlX(), sliderW, 0, max, key, () -> valueOf(field),
                value -> screen.changeLive(() -> write.accept(value)))
                .withValueText(value -> text("detail.percent", value)).withMixed();
        cards.iconButton(Variant.NEUTRAL, "reset", text("detail.reset_" + key), cards.controlX() + sliderW + GAP,
                "reset_" + key, () -> screen.change(reset)).activeWhen(() -> canReset(field));
        cards.nextRow();
    }

    private void buildOverrides(UiSidebar cards, Identifier sound) {
        cards.beginCard(text("detail.overrides"), CommonComponents.EMPTY);
        List<String> overrides = sortedByName(overridesOf(sound));
        if (overrides.isEmpty()) {
            cards.paragraph(text("detail.overrides.none"));
        }
        for (String island : overrides) {
            cards.labelAt(islandName(island), cards.x + 1, cards.w - CONTROL_H - 2 * GAP);
            cards.iconButton(Variant.DANGER, "trash", text("detail.remove"), cards.x + cards.w - CONTROL_H,
                    REMOVE_KEY + island,
                    () -> screen.change(() -> SOUND_SETTINGS.reset(state.mode(), sound, SoundScope.ofIsland(island))));
            cards.nextRow();
        }
        cards.endCard();
    }

    @Nullable Component tip(String key) {
        return switch (key) {
            case "test" -> text("detail.test.tooltip");
            case "show" -> shown.canShow() ? text("detail.show_in_world.tooltip", ModConfig.showInWorldDuration)
                    : text(shown.heard() ? "detail.show_in_world.no_position" : "detail.show_in_world.not_heard");
            case "editing" -> text("detail.editing.tooltip");
            case "volume" -> sliderTip(SoundTweak::volume, "detail.volume.tooltip");
            case "frequency" -> sliderTip(SoundTweak::frequency, "detail.frequency.tooltip");
            case "reset_volume" -> resetTip(SoundTweak::volume);
            case "reset_frequency" -> resetTip(SoundTweak::frequency);
            default -> key.startsWith(REMOVE_KEY) ? text("detail.remove.tooltip") : null;
        };
    }

    private Component sliderTip(ToIntFunction<SoundTweak> field, String usual) {
        return text(valueOf(field) == UiSlider.MIXED ? "detail.mixed.tooltip" : usual);
    }

    private Component resetTip(ToIntFunction<SoundTweak> field) {
        SoundTweak fallback = SOUND_SETTINGS.fallback(state.mode(), state.selected(), scopes().getFirst());
        return text("detail.reset_to", field.applyAsInt(fallback));
    }

    // Values

    private List<SoundScope> scopes() {
        return state.editingScopes();
    }

    /**
     * What everything being edited has in common, or {@link UiSlider#MIXED}.
     */
    private int valueOf(ToIntFunction<SoundTweak> field) {
        List<SoundScope> scopes = scopes();
        int first = field.applyAsInt(SOUND_SETTINGS.get(state.mode(), state.selected(), scopes.getFirst()));
        for (int i = 1; i < scopes.size(); i++) {
            if (field.applyAsInt(SOUND_SETTINGS.get(state.mode(), state.selected(), scopes.get(i))) != first) {
                return UiSlider.MIXED;
            }
        }
        return first;
    }

    private boolean canReset(ToIntFunction<SoundTweak> field) {
        for (SoundScope scope : scopes()) {
            SoundTweak value = SOUND_SETTINGS.get(state.mode(), state.selected(), scope);
            SoundTweak fallback = SOUND_SETTINGS.fallback(state.mode(), state.selected(), scope);
            if (field.applyAsInt(value) != field.applyAsInt(fallback)) {
                return true;
            }
        }
        return false;
    }

    // Islands

    private Set<String> overridesOf(Identifier sound) {
        return SOUND_SETTINGS.snapshot().entry(state.mode(), sound).islands().keySet();
    }

    private static List<String> sortedByName(Collection<String> islands) {
        VisitedIslands visited = EnhancedSoundControl.VISITED_ISLANDS;
        return islands.stream()
                .sorted(Comparator.comparing(visited::name).thenComparing(Comparator.naturalOrder()))
                .toList();
    }

    /**
     * The island the player is on first, then every known, visited or overridden one by name. A picked one stays
     * even if its override was all that listed it, since the sliders still edit it.
     */
    private List<String> islandsFor(Identifier sound) {
        Set<String> all = new TreeSet<>(VisitedIslands.KNOWN_ISLANDS);
        all.addAll(EnhancedSoundControl.VISITED_ISLANDS.islands());
        all.addAll(overridesOf(sound));
        all.addAll(state.selectedIslands());
        List<String> result = new ArrayList<>(all.size() + 1);
        if (shown.here() != null) {
            result.add(shown.here().island());
            all.remove(shown.here().island());
        }
        result.addAll(sortedByName(all));
        return result;
    }

    private Component islandName(String island) {
        String name = EnhancedSoundControl.VISITED_ISLANDS.name(island);
        return shown.here() != null && island.equals(shown.here().island())
                ? text("detail.island_here", name)
                : Component.literal(name);
    }

    /**
     * Asked for again after each click, when the button has something else to say too.
     */
    private List<Item> islandItems() {
        editingButton.setMessage(editingSummary());
        Set<String> picked = state.selectedIslands();
        List<Item> items = new ArrayList<>(islands.size() + 1);
        items.add(Item.check(EVERYWHERE, picked.isEmpty(), state::clearSelectedIslands));
        for (String island : islands) {
            items.add(Item.check(islandName(island), picked.contains(island), () -> state.toggleIsland(island)));
        }
        items.set(1, items.get(1).withDivider());
        return items;
    }

    private Component editingSummary() {
        List<Component> picked = islands.stream()
                .filter(state.selectedIslands()::contains)
                .map(this::islandName)
                .toList();
        return SoundMenuScreen.pickedSummary(picked, EVERYWHERE, "detail.islands_count");
    }

    /**
     * Says whose values the sliders show.
     */
    private Component status(Identifier sound) {
        Set<String> picked = state.selectedIslands();
        if (picked.isEmpty()) {
            return text("detail.status.everywhere");
        }
        if (scopes().stream().noneMatch(scope -> SOUND_SETTINGS.hasValue(state.mode(), sound, scope))) {
            return text("detail.status.using_everywhere");
        }
        if (picked.size() == 1) {
            return text("detail.status.own");
        }
        boolean mixed = valueOf(SoundTweak::volume) == UiSlider.MIXED
                || valueOf(SoundTweak::frequency) == UiSlider.MIXED;
        return text(mixed ? "detail.status.multi_mixed" : "detail.status.multi_own");
    }

    // Actions

    private void copyId() {
        Minecraft.getInstance().keyboardHandler.setClipboard(String.valueOf(state.selected()));
        copiedUntil = Util.getMillis() + FLASH_MS;
    }

    private void playTest() {
        Identifier sound = state.selected();
        SoundSource category = catalog.entryFor(sound).categories().iterator().next();
        int volume = valueOf(SoundTweak::volume);
        if (volume == UiSlider.MIXED) {
            volume = SOUND_SETTINGS.get(state.mode(), sound, scopes().getFirst()).volume();
        }
        SoundPreview.play(sound, category, volume);
        playingUntil = Util.getMillis() + FLASH_MS;
    }

    /**
     * Marks where the sound plays for a while, and closes the menu so that can be seen.
     */
    private void showInWorld() {
        Identifier sound = state.selected();
        EnhancedSoundControl.SOUND_FINDER.start(sound, catalog.entryFor(sound).name(), Util.getMillis());
        screen.onClose();
    }

    // Drawing

    /**
     * Draws the lines that can change at any time.
     */
    private final class Area extends UiScrollArea {

        Area(int x, int y, int w, int h) {
            super(THEME, x, y, w, h, text("detail"));
        }

        @Override
        protected void renderContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int scroll) {
            long now = Util.getMillis();
            if (shown.sound() != null) {
                copyButton.setMessage(now < copiedUntil ? UiTexts.COPIED : COPY_ID);
                testButton.setMessage(now < playingUntil ? PLAYING : TEST);
            }
            for (Line line : lines) {
                int y = line.y() - scroll;
                if (!isInView(y, LINE_H)) {
                    continue;
                }
                UiText text = line.text();
                text.set(line.read().get());
                text.fit(font, line.w());
                THEME.drawText(graphics, font, text, line.x(), y, line.color().applyAsInt(THEME.colors()));
                if (text.isCut() && isMouseOver(mouseX, mouseY) && mouseX >= line.x() && mouseX < line.x() + line.w()
                        && mouseY >= y && mouseY < y + LINE_H) {
                    screen.showTooltip(graphics, line, List.of(text.get()), mouseX, mouseY);
                }
            }
        }
    }
}
