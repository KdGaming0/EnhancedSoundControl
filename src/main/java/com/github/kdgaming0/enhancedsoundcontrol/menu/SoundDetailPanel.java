package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.daqem.uilib.api.widget.IWidget;
import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.widget.ButtonWidget;
import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.Platform;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.CatalogEntry;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.SoundCatalog;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.SoundIds;
import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig;
import com.github.kdgaming0.enhancedsoundcontrol.heard.HeardSound;
import com.github.kdgaming0.enhancedsoundcontrol.heard.PlayDescription;
import com.github.kdgaming0.enhancedsoundcontrol.heard.SoundPlay;
import com.github.kdgaming0.enhancedsoundcontrol.island.VisitedIslands;
import com.github.kdgaming0.enhancedsoundcontrol.playback.SoundPreview;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundEntry;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundMode;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundScope;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundSettings;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundTweak;
import com.github.kdgaming0.enhancedsoundcontrol.ui.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.util.*;
import java.util.function.IntConsumer;
import java.util.function.ToIntFunction;

/**
 * The right-hand card. A header with the selected sound's name (large), category pill and id, heard line and
 * Copy id / Test / Show in world, then sections under small caps labels:
 * <ul>
 *   <li>Scope (SkyBlock only): the "Editing:" selector (Everywhere or an island) and a status line.</li>
 *   <li>Playback: the Volume and Frequency sliders.</li>
 *   <li>Island overrides (SkyBlock only): one row per island with its own values, each with Remove.</li>
 * </ul>
 * With nothing selected it shows a short guide instead.
 *
 * <p>The layout is fixed when the panel is built; the screen rebuilds it when the player joins or leaves
 * SkyBlock. The panel sits in a scroll container: {@link #fitHeight} makes it as tall as its content (at
 * least the card), so on a short screen everything below the card's edge scrolls into view. Widgets
 * scrolled out of the card are hidden so they can't be hovered or clicked where they would be. There is
 * one override row per island with its own values; a Remove button is added when there are more islands
 * than buttons, never taken away, and the rows are filled every frame, so an override appearing while a
 * slider is dragged doesn't rebuild anything under the mouse.
 */
public class SoundDetailPanel extends AbstractComponent {

    private static final int PADDING = 8;
    private static final int LINE = 11;
    private static final int NAME_SCALE = 2;
    private static final int BUTTON_HEIGHT = 16;
    private static final int BUTTON_TEXT_INSET = 8;
    private static final int REMOVE_BUTTON_WIDTH = 56;
    private static final int SLIDER_HEIGHT = 16;
    private static final int VOLUME_MARK = 100;
    private static final int GAP = 4;
    private static final int SECTION_GAP = 8;
    private static final int SECTION_LABEL_GAP = 4;
    private static final int STATUS_DOT = 4;
    private static final int OVERRIDE_ROW = BUTTON_HEIGHT + 2;
    private static final int EMPTY_NOTE_SCALE = 3;
    private static final int EMPTY_HINT_WIDTH = 220;
    private static final int MAX_CONTENT_WIDTH = 320;

    private static final Component COPY_ID = Component.translatable("enhancedsoundcontrol.menu.detail.copy_id");
    private static final Component COPIED = Component.translatable("enhancedsoundcontrol.menu.detail.copied");
    private static final Component TEST = Component.translatable("enhancedsoundcontrol.menu.detail.test");
    private static final Component PLAYING = Component.translatable("enhancedsoundcontrol.menu.detail.playing");
    private static final Tooltip REMOVE_TOOLTIP =
            Tooltip.create(Component.translatable("enhancedsoundcontrol.menu.detail.remove.tooltip"));
    private static final Component MIXED_TOOLTIP_TEXT =
            Component.translatable("enhancedsoundcontrol.menu.detail.mixed.tooltip");
    private static final Tooltip MIXED_TOOLTIP = Tooltip.create(MIXED_TOOLTIP_TEXT);
    private static final Tooltip SHOW_NOT_HEARD_TOOLTIP =
            Tooltip.create(Component.translatable("enhancedsoundcontrol.menu.detail.show_in_world.not_heard"));
    private static final Tooltip SHOW_NO_POSITION_TOOLTIP =
            Tooltip.create(Component.translatable("enhancedsoundcontrol.menu.detail.show_in_world.no_position"));
    private static final Component CATEGORY_LABEL = Component.translatable("enhancedsoundcontrol.menu.list.category_label")
            .withStyle(style -> style.withBold(true).withColor(Palette.rgb(Palette.TEXT_SECONDARY)));
    private static final Component ID_LABEL = Component.translatable("enhancedsoundcontrol.menu.list.id_label")
            .withStyle(style -> style.withBold(true).withColor(Palette.rgb(Palette.TEXT_SECONDARY)));
    private static final Component EDITING_LABEL = Component.translatable("enhancedsoundcontrol.menu.detail.editing");
    private static final Component OVERRIDES_NONE_LABEL =
            Component.translatable("enhancedsoundcontrol.menu.detail.overrides.none");
    private static final Component STATUS_EVERYWHERE =
            Component.translatable("enhancedsoundcontrol.menu.detail.status.everywhere");
    private static final Component STATUS_USING_EVERYWHERE =
            Component.translatable("enhancedsoundcontrol.menu.detail.status.using_everywhere");
    private static final Component EMPTY_ICON = Component.translatable("enhancedsoundcontrol.menu.detail.empty.icon");
    private static final Component EMPTY_HEADING = Component.translatable("enhancedsoundcontrol.menu.detail.none");
    private static final Component EMPTY_HINT = Component.translatable("enhancedsoundcontrol.menu.detail.empty.hint");
    private static final Component EVERYWHERE_LABEL =
            Component.translatable("enhancedsoundcontrol.menu.detail.everywhere");
    private static final List<SoundScope> EVERYWHERE_ONLY = List.of(SoundScope.EVERYWHERE);

    private static @Nullable Language cachedLanguage;
    private static String mixedLabel = "";
    private static String sectionScopeLabel = "";
    private static String sectionPlaybackLabel = "";
    private static String sectionOverridesLabel = "";
    private static int metaLabelWidth = -1;
    private static final String[] PERCENT_CACHE = new String[SoundTweak.MAX_VOLUME + 1];

    private final SoundMenuState state;
    private final SoundCatalog catalog;
    private final boolean skyBlock;
    private @Nullable Dropdown<String> editingDropdown;
    private int editingY;
    private int statusY;
    private int scopeDividerY = -1;
    private final int playbackDividerY;
    private int overridesDividerY = -1;
    private int overridesY;
    /**
     * Off SkyBlock: where the note about the sound's island values goes, under the sliders.
     */
    private int islandNoteY = -1;
    private final List<ButtonWidget> removeButtons = new ArrayList<>();
    private List<String> shownOverrides = List.of();
    private @Nullable Identifier overridesForSound;
    private @Nullable SoundMode overridesForMode;
    private @Nullable SoundSettings overridesForSettings;
    private int overridesForVisitedVersion = -1;
    private int noteIslands = -1;
    private int noteWidth = -1;
    private List<FormattedCharSequence> noteLines = List.of();
    private List<String> islandOptions = List.of();
    private @Nullable Identifier optionsForSound;
    private @Nullable SoundMode optionsForMode;
    private @Nullable SoundSettings optionsForSettings;
    private @Nullable SoundScope optionsForHere;
    private int optionsForVisitedVersion = -1;
    private final FlashTooltipButton copyButton;
    private final ButtonWidget showButton;
    private Tooltip showTooltip;
    private int showTooltipDuration = -1;
    private @Nullable Tooltip showActiveTooltip;
    private final List<AbstractWidget> soundWidgets = new ArrayList<>();
    private final List<TweakRow> tweakRows = new ArrayList<>(2);
    private final boolean[] tweakMixedTooltip = new boolean[2];

    private @Nullable Identifier heardSoundId;
    private int heardCount = -1;
    private @Nullable SoundPlay heardPlay;
    private long heardSeconds = -1;
    private @Nullable Vec3 heardFrom;
    private int heardWorld = -1;
    private @Nullable Language heardLanguage;
    private String heardLineCache = "";

    private @Nullable Identifier headerForSound;
    private int headerForWidth = -1;
    private @Nullable Language headerForLanguage;
    private String headerShownName = "";
    private String headerShownId = "";
    private @Nullable String headerForHeard;
    private String headerShownHeard = "";

    private int editingSummaryIslandsVersion = -1;
    private @Nullable SoundScope editingSummaryHere;
    private int editingSummaryVisitedVersion = -1;
    private @Nullable Language editingSummaryLanguage;
    private Component editingSummaryCache = EVERYWHERE_LABEL;

    private int emptyTextWidth = -1;
    private int emptyEdited = -1;
    private @Nullable SoundMode emptyMode;
    private @Nullable Language emptyLanguage;
    private List<FormattedCharSequence> emptyHeadingLines = List.of();
    private List<FormattedCharSequence> emptyHintLines = List.of();
    private List<FormattedCharSequence> emptySummaryLines = List.of();

    /**
     * A slider row's parts the panel draws itself: its label on the left and its number on the right.
     */
    private record TweakRow(int y, Component label, PercentSlider slider, ToIntFunction<SoundTweak> field) {
    }

    public SoundDetailPanel(int x, int y, int width, int height, SoundMenuState state, SoundCatalog catalog,
                            boolean skyBlock) {
        super(x, y, width, height);
        this.state = state;
        this.catalog = catalog;
        this.skyBlock = skyBlock;
        Font font = Minecraft.getInstance().font;
        int buttonsY = PADDING + NAME_SCALE * font.lineHeight + 3 + 3 * LINE + 2;
        Component showLabel = Component.translatable("enhancedsoundcontrol.menu.detail.show_in_world");
        int room = contentWidth();
        int copyWidth = Math.min(room, buttonWidth(font, COPY_ID));
        int testWidth = Math.min(room, buttonWidth(font, TEST));
        int showWidth = Math.min(room, buttonWidth(font, showLabel));
        int showX = PADDING + copyWidth + GAP + testWidth + GAP;
        int showY = buttonsY;
        if (showX + showWidth > contentRight()) {
            showX = PADDING;
            showY = buttonsY + BUTTON_HEIGHT + GAP;
        }
        int sectionTop = showY + BUTTON_HEIGHT;
        if (skyBlock) {
            this.scopeDividerY = sectionTop + SECTION_GAP;
            sectionTop = addEditingRow(sectionContent(scopeDividerY));
        }
        this.playbackDividerY = sectionTop + SECTION_GAP;
        int sliderY = sectionContent(playbackDividerY);
        this.copyButton = new FlashTooltipButton(PADDING, buttonsY, copyWidth,
                BUTTON_HEIGHT, COPY_ID, null, _ -> copySelectedId());
        addSoundWidget(copyButton);
        FlashTooltipButton testButton = new FlashTooltipButton(PADDING + copyWidth + GAP, copyButton.getY(),
                testWidth, BUTTON_HEIGHT, TEST,
                Component.translatable("enhancedsoundcontrol.menu.detail.test.tooltip"),
                button -> playTest((FlashTooltipButton) button)) {
            /** Silent: a click would play over the sound being tested. */
            @Override
            public void playDownSound(@NonNull SoundManager soundManager) {
            }
        };
        addSoundWidget(testButton);
        this.showButton = new ButtonWidget(showX, showY, showWidth, BUTTON_HEIGHT, showLabel,
                _ -> showInWorld());
        addSoundWidget(showButton);

        addTweakRow(sliderY, "volume", SoundTweak.MAX_VOLUME, VOLUME_MARK, SoundTweak::volume,
                value -> EnhancedSoundControl.SOUND_SETTINGS.setVolume(state.mode(), state.selected(), editingScopes(), value),
                () -> EnhancedSoundControl.SOUND_SETTINGS.resetVolume(state.mode(), state.selected(), editingScopes()));
        addTweakRow(sliderY + SLIDER_HEIGHT + GAP, "frequency", SoundTweak.MAX_FREQUENCY, -1,
                SoundTweak::frequency,
                value -> EnhancedSoundControl.SOUND_SETTINGS.setFrequency(state.mode(), state.selected(), editingScopes(), value),
                () -> EnhancedSoundControl.SOUND_SETTINGS.resetFrequency(state.mode(), state.selected(), editingScopes()));
        if (skyBlock) {
            this.overridesDividerY = sliderY + 2 * SLIDER_HEIGHT + GAP + SECTION_GAP;
            this.overridesY = sectionContent(overridesDividerY);
        } else {
            this.islandNoteY = sliderY + 2 * SLIDER_HEIGHT + GAP + SECTION_GAP;
        }
    }

    private static int buttonWidth(Font font, Component label) {
        return font.width(label) + 2 * BUTTON_TEXT_INSET;
    }

    /**
     * Where a section's content starts, below its divider and label.
     */
    private static int sectionContent(int dividerY) {
        return dividerY + 1 + SECTION_LABEL_GAP + Minecraft.getInstance().font.lineHeight + SECTION_LABEL_GAP;
    }

    private int addEditingRow(int y) {
        Font font = Minecraft.getInstance().font;
        this.editingY = y;
        int dropdownX = PADDING + font.width(Component.translatable("enhancedsoundcontrol.menu.detail.editing")) + GAP;
        this.editingDropdown = Dropdown.<String>builder(Component.translatable("enhancedsoundcontrol.menu.detail.editing"))
                .options(() -> islandOptions, this::islandOptionName)
                .selected(island -> state.selectedIslands().contains(island))
                .onPick(state::toggleIsland)
                .clearOption(Component.translatable("enhancedsoundcontrol.menu.detail.everywhere"), state::clearSelectedIslands)
                .summary(this::editingSummary)
                .multiSelect()
                .build(dropdownX, y, contentRight() - dropdownX);
        addSoundWidget(editingDropdown);
        this.statusY = y + Dropdown.HEIGHT + GAP;
        return statusY + font.lineHeight;
    }

    /**
     * Adds Remove buttons until there is one per override shown; each acts on the island in its row.
     */
    private void ensureRemoveButtons(int count) {
        int width = Math.min(REMOVE_BUTTON_WIDTH, contentWidth());
        while (removeButtons.size() < count) {
            int row = removeButtons.size();
            ButtonWidget remove = new ButtonWidget(contentRight() - width, overridesY + row * OVERRIDE_ROW,
                    width, BUTTON_HEIGHT, Component.translatable("enhancedsoundcontrol.menu.detail.remove"),
                    _ -> removeOverride(row));
            remove.setTooltip(REMOVE_TOOLTIP);
            removeButtons.add(remove);
            addWidget(remove);
            remove.uilib$updateParentPosition(getTotalX(), getTotalY());
        }
    }

    private void removeOverride(int row) {
        Identifier selected = state.selected();
        if (selected != null && row < shownOverrides.size()) {
            EnhancedSoundControl.SOUND_SETTINGS.reset(state.mode(), selected,
                    SoundScope.ofIsland(shownOverrides.get(row)));
        }
    }

    /**
     * Makes the panel as tall as its content, and at least {@code viewHeight} (the card), so the scroll
     * container around it can scroll what doesn't fit. Called every frame before drawing.
     */
    public void fitHeight(int viewHeight) {
        Identifier selected = state.selected();
        int content = 0;
        if (selected != null) {
            if (skyBlock) {
                content = overridesY + Math.max(1, overrides(selected).size()) * OVERRIDE_ROW - 2 + PADDING;
            } else {
                int islands = notedIslands(selected);
                int lines = islands == 0 ? 0 : islandNoteLines(Minecraft.getInstance().font, islands,
                        contentWidth()).size();
                content = islandNoteY + lines * LINE + PADDING;
            }
        }
        int height = Math.max(viewHeight, content);
        if (height != getHeight()) { // setHeight moves every child, so only when it changes
            setHeight(height);
        }
    }

    /**
     * The island note wrapped to {@code width}, kept while the island count and width stay the same.
     */
    private List<FormattedCharSequence> islandNoteLines(Font font, int islands, int width) {
        if (islands != noteIslands || width != noteWidth) {
            noteIslands = islands;
            noteWidth = width;
            noteLines = font.split(islandNote(islands), width);
        }
        return noteLines;
    }

    private int contentWidth() {
        return Math.min(getWidth() - 2 * PADDING, MAX_CONTENT_WIDTH);
    }

    private int contentRight() {
        return PADDING + contentWidth();
    }

    public @Nullable Dropdown<String> editingDropdown() {
        return editingDropdown;
    }

    /**
     * One slider with its reset button. The reset button is enabled while any edited scope's field differs
     * from what it falls back to, which is also what its tooltip names.
     *
     * @param name lang key suffix: {@code detail.<name>} labels the slider, {@code detail.reset_<name>} the button
     */
    private void addTweakRow(int y, String name, int max, int mark, ToIntFunction<SoundTweak> field,
                             IntConsumer write, Runnable reset) {
        Font font = Minecraft.getInstance().font;
        int labelColumn = Math.max(font.width(Component.translatable("enhancedsoundcontrol.menu.detail.volume")),
                font.width(Component.translatable("enhancedsoundcontrol.menu.detail.frequency"))) + GAP * 2;
        int numberColumn = GAP + Math.max(font.width(percent(SoundTweak.MAX_VOLUME)),
                font.width(Component.translatable("enhancedsoundcontrol.menu.detail.mixed")));
        int sliderX = PADDING + labelColumn;
        int sliderWidth = contentRight() - ResetButton.SIZE - GAP - numberColumn - sliderX;
        PercentSlider slider = new PercentSlider(sliderX, y, sliderWidth, SLIDER_HEIGHT,
                "enhancedsoundcontrol.menu.detail." + name + ".narration", max, mark,
                () -> uniformValue(field), write);
        addSoundWidget(slider);
        tweakRows.add(new TweakRow(y, Component.translatable("enhancedsoundcontrol.menu.detail." + name), slider,
                field));
        addSoundWidget(new ResetButton(contentRight() - ResetButton.SIZE, y,
                Component.translatable("enhancedsoundcontrol.menu.detail.reset_" + name),
                () -> anyChanged(field),
                () -> Component.translatable("enhancedsoundcontrol.menu.detail.reset_to", fallbackValue(field)),
                reset));
    }

    private void addSoundWidget(AbstractWidget widget) {
        soundWidgets.add(widget);
        addWidget((IWidget) widget);
    }

    private List<SoundScope> editingScopes() {
        return skyBlock ? state.editingScopes() : EVERYWHERE_ONLY;
    }

    private static void syncLanguage() {
        Language language = Language.getInstance();
        if (language != cachedLanguage) {
            cachedLanguage = language;
            mixedLabel = Component.translatable("enhancedsoundcontrol.menu.detail.mixed").getString();
            sectionScopeLabel = Component.translatable("enhancedsoundcontrol.menu.detail.section.scope")
                    .getString().toUpperCase(Locale.ROOT);
            sectionPlaybackLabel = Component.translatable("enhancedsoundcontrol.menu.detail.section.playback")
                    .getString().toUpperCase(Locale.ROOT);
            sectionOverridesLabel = Component.translatable("enhancedsoundcontrol.menu.detail.section.overrides")
                    .getString().toUpperCase(Locale.ROOT);
            metaLabelWidth = -1;
            Arrays.fill(PERCENT_CACHE, null);
        }
    }

    private void refreshIslandOptions(Identifier sound) {
        VisitedIslands visited = EnhancedSoundControl.VISITED_ISLANDS;
        SoundScope here = EnhancedSoundControl.ISLANDS.currentIsland();
        SoundMode mode = state.mode();
        SoundSettings settings = EnhancedSoundControl.SOUND_SETTINGS.snapshot();
        int visitedVersion = visited.version();
        if (sound.equals(optionsForSound) && mode == optionsForMode && settings == optionsForSettings
                && Objects.equals(here, optionsForHere) && visitedVersion == optionsForVisitedVersion) {
            return;
        }
        optionsForSound = sound;
        optionsForMode = mode;
        optionsForSettings = settings;
        optionsForHere = here;
        optionsForVisitedVersion = visitedVersion;
        TreeSet<String> others = new TreeSet<>(Comparator.comparing(visited::name).thenComparing(island -> island));
        others.addAll(VisitedIslands.KNOWN_ISLANDS);
        others.addAll(visited.islands());
        others.addAll(overrides(sound));
        List<String> options = new ArrayList<>(others.size() + 1);
        if (here != null) {
            options.add(here.island());
            others.remove(here.island());
        }
        options.addAll(others);
        islandOptions = options;
    }

    private Set<String> overrides(Identifier sound) {
        SoundEntry entry = EnhancedSoundControl.SOUND_SETTINGS.edited(state.mode()).get(sound);
        return entry != null ? entry.islands().keySet() : Set.of();
    }

    private Component islandOptionName(String island) {
        String name = EnhancedSoundControl.VISITED_ISLANDS.name(island);
        SoundScope here = EnhancedSoundControl.ISLANDS.currentIsland();
        return here != null && island.equals(here.island())
                ? Component.translatable("enhancedsoundcontrol.menu.detail.island_here", name)
                : Component.literal(name);
    }

    private Component editingSummary() {
        Set<String> picked = state.selectedIslands();
        if (picked.isEmpty()) {
            return EVERYWHERE_LABEL;
        }
        int islandsVersion = state.selectedIslandsVersion();
        SoundScope here = EnhancedSoundControl.ISLANDS.currentIsland();
        int visitedVersion = EnhancedSoundControl.VISITED_ISLANDS.version();
        Language language = Language.getInstance();
        if (islandsVersion == editingSummaryIslandsVersion && Objects.equals(here, editingSummaryHere)
                && visitedVersion == editingSummaryVisitedVersion && language == editingSummaryLanguage) {
            return editingSummaryCache;
        }
        editingSummaryIslandsVersion = islandsVersion;
        editingSummaryHere = here;
        editingSummaryVisitedVersion = visitedVersion;
        editingSummaryLanguage = language;
        if (picked.size() > 2) {
            editingSummaryCache = Component.translatable("enhancedsoundcontrol.menu.detail.islands_count", picked.size());
            return editingSummaryCache;
        }
        String first = null;
        String second = null;
        for (String option : islandOptions) {
            if (picked.contains(option)) {
                if (first == null) {
                    first = option;
                } else {
                    second = option;
                    break;
                }
            }
        }
        if (first == null) {
            Iterator<String> it = picked.iterator();
            first = it.next();
            if (it.hasNext()) {
                second = it.next();
            }
        }
        Component firstName = islandOptionName(first);
        editingSummaryCache = second == null ? firstName
                : Component.translatable("enhancedsoundcontrol.menu.detail.islands_pair", firstName, islandOptionName(second));
        return editingSummaryCache;
    }

    /**
     * The value of {@code field} across all edited scopes, or {@link PercentSlider#MIXED} when they disagree.
     */
    private int uniformValue(ToIntFunction<SoundTweak> field) {
        List<SoundScope> scopes = editingScopes();
        int first = field.applyAsInt(EnhancedSoundControl.SOUND_SETTINGS.get(state.mode(), state.selected(), scopes.getFirst()));
        for (int i = 1; i < scopes.size(); i++) {
            int value = field.applyAsInt(EnhancedSoundControl.SOUND_SETTINGS.get(state.mode(), state.selected(), scopes.get(i)));
            if (value != first) {
                return PercentSlider.MIXED;
            }
        }
        return first;
    }

    private boolean anyChanged(ToIntFunction<SoundTweak> field) {
        for (SoundScope scope : editingScopes()) {
            SoundTweak current = EnhancedSoundControl.SOUND_SETTINGS.get(state.mode(), state.selected(), scope);
            SoundTweak fallback = EnhancedSoundControl.SOUND_SETTINGS.fallback(state.mode(), state.selected(), scope);
            if (field.applyAsInt(current) != field.applyAsInt(fallback)) {
                return true;
            }
        }
        return false;
    }

    private int fallbackValue(ToIntFunction<SoundTweak> field) {
        SoundTweak fallback = EnhancedSoundControl.SOUND_SETTINGS.fallback(state.mode(), state.selected(),
                editingScopes().getFirst());
        return field.applyAsInt(fallback);
    }

    private void playTest(FlashTooltipButton button) {
        Identifier selected = state.selected();
        if (selected == null) {
            return;
        }
        SoundSource category = catalog.entryFor(selected).categories().iterator().next();
        int volume = uniformValue(SoundTweak::volume);
        if (volume == PercentSlider.MIXED) {
            volume = EnhancedSoundControl.SOUND_SETTINGS.get(state.mode(), selected, editingScopes().getFirst()).volume();
        }
        SoundPreview.play(selected, category, volume);
        button.flash(PLAYING);
    }

    /**
     * Marks where the selected sound plays for the next 30 seconds, and closes the menu so they can be seen.
     */
    private void showInWorld() {
        Identifier selected = state.selected();
        LocalPlayer player = Minecraft.getInstance().player;
        if (selected == null || player == null) {
            return;
        }
        CatalogEntry entry = catalog.get(selected);
        Component name = entry != null ? entry.name() : Component.literal(SoundIds.display(selected));
        EnhancedSoundControl.SOUND_FINDER.start(selected, name, Util.getMillis());
        Minecraft.getInstance().gui.setScreen(null);
    }

    private void copySelectedId() {
        Identifier selected = state.selected();
        if (selected != null) {
            Minecraft.getInstance().keyboardHandler.setClipboard(selected.toString());
            copyButton.flash(COPIED);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick,
                                   int parentWidth, int parentHeight) {
        Identifier selected = state.selected();
        int viewTop = getParentY();
        int viewBottom = viewTop + parentHeight;
        for (AbstractWidget widget : soundWidgets) {
            //? if <26.4 {
            widget.visible = selected != null && inView(widget, viewTop, viewBottom);
            //?} else
            //widget.setVisible(selected != null && inView(widget, viewTop, viewBottom));
        }

        Font font = Minecraft.getInstance().font;
        int x = getTotalX() + PADDING;
        int y = getTotalY() + PADDING;
        int textWidth = contentWidth();

        if (selected == null) {
            //? if <26.4 {
            removeButtons.forEach(button -> button.visible = false);
            //?} else
            //removeButtons.forEach(button -> button.setVisible(false));
            extractEmptyState(graphics, font, getWidth() - 2 * PADDING, parentHeight);
            return;
        }

        HeardSound heard = EnhancedSoundControl.PLAY_LOG.heard(selected);
        showButton.active = Minecraft.getInstance().player != null && EnhancedSoundControl.SOUND_FINDER.canShow(heard);
        if (showActiveTooltip == null || showTooltipDuration != ModConfig.showInWorldDuration) {
            showTooltipDuration = ModConfig.showInWorldDuration;
            showActiveTooltip = Tooltip.create(Component.translatable(
                    "enhancedsoundcontrol.menu.detail.show_in_world.tooltip", showTooltipDuration));
        }
        Tooltip tooltip = showButton.active ? showActiveTooltip
                : heard == null ? SHOW_NOT_HEARD_TOOLTIP : SHOW_NO_POSITION_TOOLTIP;
        if (tooltip != showTooltip) {
            showTooltip = tooltip;
            showButton.setTooltip(tooltip);
        }

        syncLanguage();
        if (metaLabelWidth < 0) {
            metaLabelWidth = Math.max(font.width(CATEGORY_LABEL), font.width(ID_LABEL));
        }
        CatalogEntry entry = catalog.entryFor(selected);
        int valueX = x + metaLabelWidth;
        String heardText = heardLine(selected, heard);
        Language language = Language.getInstance();
        if (!selected.equals(headerForSound) || textWidth != headerForWidth || language != headerForLanguage) {
            headerForSound = selected;
            headerForWidth = textWidth;
            headerForLanguage = language;
            headerShownName = Text.ellipsize(font, entry.plainName(), textWidth / NAME_SCALE);
            headerShownId = Text.ellipsize(font, SoundIds.display(selected), textWidth - metaLabelWidth);
            headerForHeard = null;
        }
        if (!heardText.equals(headerForHeard)) {
            headerForHeard = heardText;
            headerShownHeard = Text.ellipsize(font, heardText, textWidth);
        }

        int nameHeight = NAME_SCALE * font.lineHeight;
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(NAME_SCALE, NAME_SCALE);
        graphics.text(font, headerShownName, 0, 0, Palette.TEXT, false);
        graphics.pose().popMatrix();
        int metaY = y + nameHeight + 3;

        graphics.text(font, CATEGORY_LABEL, x, metaY, Palette.TEXT, false);
        String category = SoundRow.categoryLabel(entry.categories());
        if (!category.isEmpty()) {
            Pill.draw(graphics, font, category, valueX, metaY, false);
        }

        int idY = metaY + LINE;
        graphics.text(font, ID_LABEL, x, idY, Palette.TEXT, false);
        graphics.text(font, headerShownId, valueX, idY, Palette.TEXT_MUTED, false);

        graphics.text(font, headerShownHeard, x, idY + LINE, Palette.TEXT_MUTED, false);

        int top = getTotalY();
        if (scopeDividerY >= 0) {
            extractSection(graphics, font, sectionScopeLabel, top + scopeDividerY);
        }
        extractSection(graphics, font, sectionPlaybackLabel, top + playbackDividerY);
        extractTweakRows(graphics, font, x, mouseX, mouseY);
        if (skyBlock) {
            extractScope(graphics, font, selected, x, textWidth);
            extractSection(graphics, font, sectionOverridesLabel, top + overridesDividerY);
            extractOverrides(graphics, font, selected, x, textWidth, viewTop, viewBottom);
        } else {
            extractIslandNote(graphics, font, selected, x, textWidth);
        }
    }

    /**
     * Whether any of {@code widget} shows between the scroll container's top and bottom.
     */
    private static boolean inView(AbstractWidget widget, int viewTop, int viewBottom) {
        return widget.getBottom() > viewTop && widget.getY() < viewBottom;
    }

    /**
     * How many islands the off-SkyBlock note mentions: none where SkyBlock isn't supported (NeoForge), since
     * the note says to join SkyBlock to edit them.
     */
    private int notedIslands(Identifier selected) {
        return Platform.SKYBLOCK ? overrides(selected).size() : 0;
    }

    private static Component islandNote(int islands) {
        return Component.translatable(islands == 1
                ? "enhancedsoundcontrol.menu.detail.island_note.one"
                : "enhancedsoundcontrol.menu.detail.island_note", islands);
    }

    /**
     * Off SkyBlock island values can't be edited (or heard), so say they exist and where to edit them.
     */
    private void extractIslandNote(GuiGraphicsExtractor graphics, Font font, Identifier selected, int x,
                                   int textWidth) {
        int islands = notedIslands(selected);
        if (islands == 0) {
            return;
        }
        int y = getTotalY() + islandNoteY;
        for (FormattedCharSequence line : islandNoteLines(font, islands, textWidth)) {
            graphics.text(font, line, x, y, Palette.TEXT_MUTED, false);
            y += LINE;
        }
    }

    /**
     * Each slider's label, and its number (or "Mixed" when editing islands with different values): amber when
     * it differs from what Reset would restore.
     */
    private void extractTweakRows(GuiGraphicsExtractor graphics, Font font, int x, int mouseX, int mouseY) {
        int numberRight = getTotalX() + contentRight() - ResetButton.SIZE - GAP;
        for (int i = 0; i < tweakRows.size(); i++) {
            TweakRow row = tweakRows.get(i);
            int rowTop = getTotalY() + row.y();
            int textY = rowTop + (SLIDER_HEIGHT - font.lineHeight) / 2 + 1;
            graphics.text(font, row.label(), x, textY, Palette.TEXT_SECONDARY, false);
            boolean mixed = row.slider().isMixed();
            if (mixed != tweakMixedTooltip[i]) {
                tweakMixedTooltip[i] = mixed;
                row.slider().setTooltip(mixed ? MIXED_TOOLTIP : null);
            }
            String number = mixed ? mixedLabel : percent(row.slider().shownPercent());
            int numberWidth = font.width(number);
            int numberX = numberRight - numberWidth;
            boolean changed = mixed || anyChanged(row.field());
            graphics.text(font, number, numberX, textY,
                    changed ? Palette.ACCENT : Palette.TEXT_MUTED, false);
            if (mixed && mouseX >= numberX && mouseX < numberRight
                    && mouseY >= rowTop && mouseY < rowTop + SLIDER_HEIGHT) {
                graphics.setTooltipForNextFrame(font, font.split(MIXED_TOOLTIP_TEXT, 200), mouseX, mouseY);
            }
        }
    }

    private static String percent(int value) {
        syncLanguage();
        if (value >= 0 && value < PERCENT_CACHE.length) {
            String cached = PERCENT_CACHE[value];
            if (cached == null) {
                cached = Component.translatable("enhancedsoundcontrol.menu.detail.percent", value).getString();
                PERCENT_CACHE[value] = cached;
            }
            return cached;
        }
        return Component.translatable("enhancedsoundcontrol.menu.detail.percent", value).getString();
    }

    /**
     * A section's divider across the content and its small grey caps label.
     */
    private void extractSection(GuiGraphicsExtractor graphics, Font font, String label, int dividerY) {
        graphics.fill(getTotalX() + PADDING, dividerY, getTotalX() + contentRight(), dividerY + 1,
                Palette.DIVIDER);
        graphics.text(font, label, getTotalX() + PADDING, dividerY + 1 + SECTION_LABEL_GAP, Palette.TEXT_FAINT, false);
    }

    private void extractScope(GuiGraphicsExtractor graphics, Font font, Identifier selected, int x, int textWidth) {
        refreshIslandOptions(selected);
        Set<String> picked = state.selectedIslands();

        int top = getTotalY();
        graphics.text(font, EDITING_LABEL,
                x, top + editingY + (Dropdown.HEIGHT - font.lineHeight) / 2 + 1, Palette.TEXT_SECONDARY, false);

        boolean accent = false;
        Component status;
        if (picked.isEmpty()) {
            status = STATUS_EVERYWHERE;
        } else if (picked.size() == 1) {
            String only = picked.iterator().next();
            boolean ownValues = EnhancedSoundControl.SOUND_SETTINGS.hasValue(state.mode(), selected,
                    SoundScope.ofIsland(only));
            accent = ownValues;
            String island = EnhancedSoundControl.VISITED_ISLANDS.name(only);
            status = ownValues
                    ? Component.translatable("enhancedsoundcontrol.menu.detail.status.own", island)
                    : STATUS_USING_EVERYWHERE;
        } else {
            boolean mixed = uniformValue(SoundTweak::volume) == PercentSlider.MIXED
                    || uniformValue(SoundTweak::frequency) == PercentSlider.MIXED;
            boolean anyOwn = false;
            SoundMode mode = state.mode();
            for (String island : picked) {
                if (EnhancedSoundControl.SOUND_SETTINGS.hasValue(mode, selected, SoundScope.ofIsland(island))) {
                    anyOwn = true;
                    break;
                }
            }
            accent = mixed || anyOwn;
            if (mixed) {
                status = Component.translatable("enhancedsoundcontrol.menu.detail.status.multi_mixed", picked.size());
            } else if (anyOwn) {
                status = Component.translatable("enhancedsoundcontrol.menu.detail.status.multi_own", picked.size());
            } else {
                status = Component.translatable("enhancedsoundcontrol.menu.detail.status.multi_everywhere", picked.size());
            }
        }
        int dotY = top + statusY + (font.lineHeight - STATUS_DOT) / 2 - 1;
        graphics.fill(x, dotY, x + STATUS_DOT, dotY + STATUS_DOT, accent ? Palette.ACCENT : Palette.TEXT_FAINT);
        int textX = x + STATUS_DOT + GAP;
        graphics.text(font, Text.ellipsize(font, status.getString(), textWidth - (textX - x)), textX, top + statusY,
                accent ? Palette.ACCENT : Palette.TEXT_MUTED, false);
    }

    /**
     * One row per island with its own values, sorted by name, each with its Remove.
     */
    private void extractOverrides(GuiGraphicsExtractor graphics, Font font, Identifier selected, int x,
                                  int textWidth, int viewTop, int viewBottom) {
        VisitedIslands visited = EnhancedSoundControl.VISITED_ISLANDS;
        SoundMode mode = state.mode();
        SoundSettings settings = EnhancedSoundControl.SOUND_SETTINGS.snapshot();
        int visitedVersion = visited.version();
        if (!selected.equals(overridesForSound) || mode != overridesForMode || settings != overridesForSettings
                || visitedVersion != overridesForVisitedVersion) {
            overridesForSound = selected;
            overridesForMode = mode;
            overridesForSettings = settings;
            overridesForVisitedVersion = visitedVersion;
            Set<String> rawOverrides = overrides(selected);
            if (rawOverrides.isEmpty()) {
                shownOverrides = List.of();
            } else {
                List<String> sorted = new ArrayList<>(rawOverrides);
                sorted.sort(Comparator.comparing(visited::name).thenComparing(island -> island));
                shownOverrides = sorted;
            }
        }
        ensureRemoveButtons(shownOverrides.size());
        for (int i = 0; i < removeButtons.size(); i++) {
            ButtonWidget remove = removeButtons.get(i);
            //? if <26.4 {
            remove.visible = i < shownOverrides.size() && inView(remove, viewTop, viewBottom);
            //?} else
            //remove.setVisible(i < shownOverrides.size() && inView(remove, viewTop, viewBottom));
        }
        int top = getTotalY() + overridesY;
        if (shownOverrides.isEmpty()) {
            graphics.text(font, OVERRIDES_NONE_LABEL,
                    x, top + (BUTTON_HEIGHT - font.lineHeight) / 2 + 1, Palette.TEXT_MUTED, false);
            return;
        }
        int nameWidth = textWidth - Math.min(REMOVE_BUTTON_WIDTH, textWidth) - GAP;
        for (int i = 0; i < shownOverrides.size(); i++) {
            String name = islandOptionName(shownOverrides.get(i)).getString();
            graphics.text(font, Text.ellipsize(font, name, nameWidth), x,
                    top + i * OVERRIDE_ROW + (BUTTON_HEIGHT - font.lineHeight) / 2 + 1, Palette.TEXT_SECONDARY, false);
        }
    }

    /**
     * With nothing selected: a large note, what to do, and how many sounds are edited in this mode.
     */
    private void extractEmptyState(GuiGraphicsExtractor graphics, Font font, int textWidth, int viewHeight) {
        SoundMode mode = state.mode();
        int edited = EnhancedSoundControl.SOUND_SETTINGS.edited(mode).size();
        Language language = Language.getInstance();
        if (textWidth != emptyTextWidth || edited != emptyEdited || mode != emptyMode || language != emptyLanguage) {
            emptyTextWidth = textWidth;
            emptyEdited = edited;
            emptyMode = mode;
            emptyLanguage = language;
            emptyHeadingLines = font.split(EMPTY_HEADING, textWidth);
            emptyHintLines = font.split(EMPTY_HINT, Math.min(textWidth, EMPTY_HINT_WIDTH));
            Component modeName = Component.translatable("enhancedsoundcontrol.mode." + mode.id());
            Component summary = switch (edited) {
                case 0 -> Component.translatable("enhancedsoundcontrol.menu.detail.empty.edited.none", modeName);
                case 1 -> Component.translatable("enhancedsoundcontrol.menu.detail.empty.edited.one", modeName);
                default -> Component.translatable("enhancedsoundcontrol.menu.detail.empty.edited", edited, modeName);
            };
            emptySummaryLines = font.split(summary, textWidth);
        }

        int noteHeight = EMPTY_NOTE_SCALE * font.lineHeight;
        int blockHeight = noteHeight + GAP * 2 + emptyHeadingLines.size() * LINE + GAP + emptyHintLines.size() * LINE
                + GAP * 2 + emptySummaryLines.size() * LINE;
        int centerX = getTotalX() + getWidth() / 2;
        int y = getTotalY() + (viewHeight - blockHeight) / 2;

        graphics.pose().pushMatrix();
        graphics.pose().translate(centerX, y);
        graphics.pose().scale(EMPTY_NOTE_SCALE, EMPTY_NOTE_SCALE);
        graphics.centeredText(font, EMPTY_ICON, 0, 0, Palette.TEXT_FAINT);
        graphics.pose().popMatrix();
        y += noteHeight + GAP * 2;

        y = centeredLines(graphics, font, emptyHeadingLines, centerX, y, Palette.TEXT);
        y += GAP;
        y = centeredLines(graphics, font, emptyHintLines, centerX, y, Palette.TEXT_MUTED);
        y += GAP * 2;
        centeredLines(graphics, font, emptySummaryLines, centerX, y, Palette.TEXT_FAINT);
    }

    /**
     * Draws wrapped lines centred on {@code centerX}; returns the y below them.
     */
    private static int centeredLines(GuiGraphicsExtractor graphics, Font font, List<FormattedCharSequence> lines,
                                     int centerX, int y, int color) {
        for (FormattedCharSequence line : lines) {
            graphics.centeredText(font, line, centerX, y, color);
            y += LINE;
        }
        return y;
    }

    private String heardLine(Identifier sound, @Nullable HeardSound heard) {
        Language language = Language.getInstance();
        if (heard == null) {
            if (!sound.equals(heardSoundId) || heardPlay != null || language != heardLanguage) {
                heardSoundId = sound;
                heardPlay = null;
                heardCount = -1;
                heardSeconds = -1;
                heardFrom = null;
                heardWorld = -1;
                heardLanguage = language;
                heardLineCache = Component.translatable("enhancedsoundcontrol.menu.detail.not_heard").getString();
            }
            return heardLineCache;
        }
        long now = Util.getMillis();
        SoundPlay last = heard.last();
        long seconds = (now - last.time()) / 1000;
        LocalPlayer player = Minecraft.getInstance().player;
        Vec3 from = player != null ? player.position() : null;
        int world = EnhancedSoundControl.PLAY_LOG.world();
        if (!sound.equals(heardSoundId) || heardCount != heard.count() || heardPlay != last
                || heardSeconds != seconds || !Objects.equals(heardFrom, from) || heardWorld != world
                || language != heardLanguage) {
            heardSoundId = sound;
            heardCount = heard.count();
            heardPlay = last;
            heardSeconds = seconds;
            heardFrom = from;
            heardWorld = world;
            heardLanguage = language;
            heardLineCache = Component.translatable("enhancedsoundcontrol.menu.detail.heard",
                    PlayDescription.summarize(heard, player, now)).getString();
        }
        return heardLineCache;
    }
}
