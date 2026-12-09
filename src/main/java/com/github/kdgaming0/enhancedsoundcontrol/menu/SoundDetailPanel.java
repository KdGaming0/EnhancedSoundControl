package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.daqem.uilib.api.widget.IWidget;
import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.widget.ButtonWidget;
import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.CatalogEntry;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.SoundCatalog;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.SoundIds;
import com.github.kdgaming0.enhancedsoundcontrol.heard.HeardSound;
import com.github.kdgaming0.enhancedsoundcontrol.heard.PlayDescription;
import com.github.kdgaming0.enhancedsoundcontrol.island.VisitedIslands;
import com.github.kdgaming0.enhancedsoundcontrol.playback.SoundPreview;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundEntry;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundScope;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundTweak;
import com.github.kdgaming0.enhancedsoundcontrol.ui.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Util;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.util.*;
import java.util.function.BiFunction;
import java.util.function.ToIntFunction;

/**
 * The right-hand panel: the selected sound's name, id, Copy id / Test / Show in world, and its Volume and
 * Frequency sliders. Shows a hint while nothing is selected.
 *
 * <p>On SkyBlock it adds where the sliders apply: an "Editing:" selector (Everywhere or an island) with a
 * status line under it, and below the sliders a Remove override button and the "Overrides on:" line.
 * The layout is fixed when the panel is built; the screen rebuilds it when the player joins or leaves
 * SkyBlock.
 */
public class SoundDetailPanel extends AbstractComponent {

    private static final int PADDING = 8;
    private static final int LINE = 11;
    private static final int BUTTON_HEIGHT = 16;
    private static final int COPY_BUTTON_WIDTH = 60;
    private static final int TEST_BUTTON_WIDTH = 50;
    private static final int SHOW_BUTTON_WIDTH = 80;
    private static final int REMOVE_BUTTON_WIDTH = 100;
    private static final int SLIDER_HEIGHT = 16;
    private static final int GAP = 4;

    private static final int NAME_COLOR = 0xFFFFFFFF;
    private static final int ID_COLOR = 0xFF808080;
    private static final int HINT_COLOR = 0xFF808080;
    private static final int HEARD_COLOR = 0xFFA0A0A0;
    private static final int LABEL_COLOR = 0xFFE0E0E0;
    private static final int STATUS_COLOR = 0xFFA0A0A0;
    private static final int OWN_VALUES_COLOR = 0xFFFFB020;
    private static final int HEADER_LINES = 3;

    private static final Component COPY_ID = Component.translatable("enhancedsoundcontrol.menu.detail.copy_id");
    private static final Component COPIED = Component.translatable("enhancedsoundcontrol.menu.detail.copied");
    private static final Component TEST = Component.translatable("enhancedsoundcontrol.menu.detail.test");
    private static final Component PLAYING = Component.translatable("enhancedsoundcontrol.menu.detail.playing");
    private static final Tooltip SHOW_TOOLTIP =
            Tooltip.create(Component.translatable("enhancedsoundcontrol.menu.detail.show_in_world.tooltip"));
    private static final Tooltip SHOW_NOT_HEARD_TOOLTIP =
            Tooltip.create(Component.translatable("enhancedsoundcontrol.menu.detail.show_in_world.not_heard"));
    private static final Tooltip SHOW_NO_POSITION_TOOLTIP =
            Tooltip.create(Component.translatable("enhancedsoundcontrol.menu.detail.show_in_world.no_position"));

    private final SoundMenuState state;
    private final SoundCatalog catalog;
    private final boolean skyBlock;
    private @Nullable Dropdown<SoundScope> editingDropdown;
    private @Nullable ButtonWidget removeOverrideButton;
    private int editingY;
    private int statusY;
    private int overridesY;
    private List<SoundScope> scopeOptions = List.of(SoundScope.EVERYWHERE);
    private final FlashTooltipButton copyButton;
    private final ButtonWidget showButton;
    private Tooltip showTooltip;
    private final List<AbstractWidget> soundWidgets = new ArrayList<>();

    public SoundDetailPanel(int x, int y, int width, int height, SoundMenuState state, SoundCatalog catalog,
                            boolean skyBlock) {
        super(x, y, width, height);
        this.state = state;
        this.catalog = catalog;
        this.skyBlock = skyBlock;
        int sliderY = PADDING + HEADER_LINES * LINE + 2 + BUTTON_HEIGHT + PADDING;
        if (skyBlock) {
            sliderY = addEditingRow(sliderY);
        }
        this.copyButton = new FlashTooltipButton(PADDING, PADDING + HEADER_LINES * LINE + 2, COPY_BUTTON_WIDTH,
                BUTTON_HEIGHT, COPY_ID, null, button -> copySelectedId());
        addSoundWidget(copyButton);
        FlashTooltipButton testButton = new FlashTooltipButton(PADDING + COPY_BUTTON_WIDTH + GAP, copyButton.getY(),
                TEST_BUTTON_WIDTH, BUTTON_HEIGHT, TEST,
                Component.translatable("enhancedsoundcontrol.menu.detail.test.tooltip"),
                button -> playTest((FlashTooltipButton) button)) {
            /** Silent: a click would play over the sound being tested. */
            @Override
            public void playDownSound(@NonNull SoundManager soundManager) {
            }
        };
        addSoundWidget(testButton);
        int showX = testButton.getX() + TEST_BUTTON_WIDTH + GAP;
        this.showButton = new ButtonWidget(showX, copyButton.getY(),
                Math.min(SHOW_BUTTON_WIDTH, getWidth() - PADDING - showX), BUTTON_HEIGHT,
                Component.translatable("enhancedsoundcontrol.menu.detail.show_in_world"), button -> showInWorld());
        addSoundWidget(showButton);

        addTweakRow(sliderY, "volume", SoundTweak.MAX_VOLUME, SoundTweak::volume, SoundTweak::withVolume,
                () -> EnhancedSoundControl.SOUND_SETTINGS.resetVolume(state.mode(), state.selected(), scope()));
        addTweakRow(sliderY + SLIDER_HEIGHT + GAP, "frequency", SoundTweak.MAX_FREQUENCY,
                SoundTweak::frequency, SoundTweak::withFrequency,
                () -> EnhancedSoundControl.SOUND_SETTINGS.resetFrequency(state.mode(), state.selected(), scope()));
        if (skyBlock) {
            addOverrideRow(sliderY + 2 * SLIDER_HEIGHT + GAP + PADDING);
        }
    }

    private int addEditingRow(int y) {
        Font font = Minecraft.getInstance().font;
        this.editingY = y;
        int dropdownX = PADDING + font.width(Component.translatable("enhancedsoundcontrol.menu.detail.editing")) + GAP;
        this.editingDropdown = Dropdown.<SoundScope>builder(Component.translatable("enhancedsoundcontrol.menu.detail.editing"))
                .options(() -> scopeOptions, this::scopeName)
                .selected(option -> option.equals(state.scope()))
                .onPick(state::setScope)
                .summary(() -> scopeName(state.scope()))
                .build(dropdownX, y, getWidth() - PADDING - dropdownX);
        addSoundWidget(editingDropdown);
        this.statusY = y + Dropdown.HEIGHT + GAP;
        return statusY + LINE + GAP;
    }

    private void addOverrideRow(int y) {
        this.removeOverrideButton = new ButtonWidget(PADDING, y,
                Math.min(REMOVE_BUTTON_WIDTH, getWidth() - 2 * PADDING), BUTTON_HEIGHT,
                Component.translatable("enhancedsoundcontrol.menu.detail.remove_override"),
                button -> EnhancedSoundControl.SOUND_SETTINGS.reset(state.mode(), state.selected(), state.scope()));
        addSoundWidget(removeOverrideButton);
        this.overridesY = y + BUTTON_HEIGHT + GAP;
    }

    public @Nullable Dropdown<SoundScope> editingDropdown() {
        return editingDropdown;
    }

    /**
     * One slider with its reset button. The reset button is enabled while the field differs from what it
     * falls back to, which is also what its tooltip names.
     *
     * @param name lang key suffix: {@code detail.<name>} labels the slider, {@code detail.reset_<name>} the button
     */
    private void addTweakRow(int y, String name, int max, ToIntFunction<SoundTweak> field,
                             BiFunction<SoundTweak, Integer, SoundTweak> withField, Runnable reset) {
        int sliderWidth = getWidth() - 2 * PADDING - GAP - ResetButton.SIZE;
        addSoundWidget(new PercentSlider(PADDING, y, sliderWidth, SLIDER_HEIGHT,
                "enhancedsoundcontrol.menu.detail." + name, max,
                () -> field.applyAsInt(current()), value -> edit(withField.apply(current(), value))));
        addSoundWidget(new ResetButton(PADDING + sliderWidth + GAP, y,
                Component.translatable("enhancedsoundcontrol.menu.detail.reset_" + name),
                () -> field.applyAsInt(current()) != field.applyAsInt(fallback()),
                () -> Component.translatable("enhancedsoundcontrol.menu.detail.reset_to", field.applyAsInt(fallback())),
                reset));
    }

    private void addSoundWidget(AbstractWidget widget) {
        soundWidgets.add(widget);
        addWidget((IWidget) widget);
    }

    private SoundScope scope() {
        return skyBlock ? state.scope() : SoundScope.EVERYWHERE;
    }

    private List<SoundScope> scopeOptions(Identifier sound) {
        VisitedIslands visited = EnhancedSoundControl.VISITED_ISLANDS;
        SoundScope here = EnhancedSoundControl.ISLANDS.currentIsland();
        TreeSet<String> others = new TreeSet<>(Comparator.comparing(visited::name).thenComparing(island -> island));
        others.addAll(visited.islands());
        others.addAll(overrides(sound));
        List<SoundScope> options = new ArrayList<>(others.size() + 2);
        options.add(SoundScope.EVERYWHERE);
        if (here != null) {
            options.add(here);
            others.remove(here.island());
        }
        others.forEach(island -> options.add(SoundScope.ofIsland(island)));
        return options;
    }

    private Set<String> overrides(Identifier sound) {
        SoundEntry entry = EnhancedSoundControl.SOUND_SETTINGS.edited(state.mode()).get(sound);
        return entry != null ? entry.islands().keySet() : Set.of();
    }

    private Component scopeName(SoundScope scope) {
        if (scope.isEverywhere()) {
            return Component.translatable("enhancedsoundcontrol.menu.detail.everywhere");
        }
        String name = EnhancedSoundControl.VISITED_ISLANDS.name(scope.island());
        return scope.equals(EnhancedSoundControl.ISLANDS.currentIsland())
                ? Component.translatable("enhancedsoundcontrol.menu.detail.island_here", name)
                : Component.literal(name);
    }

    /**
     * The selected sound's value in the edited scope. Only call while a sound is selected.
     */
    private SoundTweak current() {
        return EnhancedSoundControl.SOUND_SETTINGS.get(state.mode(), state.selected(), scope());
    }

    private SoundTweak fallback() {
        return EnhancedSoundControl.SOUND_SETTINGS.fallback(state.mode(), state.selected(), scope());
    }

    private void edit(SoundTweak tweak) {
        EnhancedSoundControl.SOUND_SETTINGS.set(state.mode(), state.selected(), scope(), tweak);
    }

    private void playTest(FlashTooltipButton button) {
        Identifier selected = state.selected();
        if (selected == null) {
            return;
        }
        SoundSource category = catalog.entryFor(selected).categories().iterator().next();
        SoundPreview.play(selected, category, current().volume());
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
        for (AbstractWidget widget : soundWidgets) {
            widget.visible = selected != null;
        }

        Font font = Minecraft.getInstance().font;
        int x = getTotalX() + PADDING;
        int y = getTotalY() + PADDING;
        int textWidth = getWidth() - 2 * PADDING;

        if (selected == null) {
            graphics.centeredText(font, Component.translatable("enhancedsoundcontrol.menu.detail.none"),
                    getTotalX() + getWidth() / 2, getTotalY() + getHeight() / 2 - font.lineHeight / 2, HINT_COLOR);
            return;
        }

        HeardSound heard = EnhancedSoundControl.PLAY_LOG.heard(selected);
        showButton.active = Minecraft.getInstance().player != null && EnhancedSoundControl.SOUND_FINDER.canShow(heard);
        Tooltip tooltip = showButton.active ? SHOW_TOOLTIP
                : heard == null ? SHOW_NOT_HEARD_TOOLTIP : SHOW_NO_POSITION_TOOLTIP;
        if (tooltip != showTooltip) {
            showTooltip = tooltip;
            showButton.setTooltip(tooltip);
        }

        CatalogEntry entry = catalog.get(selected);
        String name = entry != null ? entry.name().getString() : SoundIds.display(selected);
        graphics.text(font, Text.ellipsize(font, name, textWidth), x, y, NAME_COLOR, false);
        graphics.text(font, Text.ellipsize(font, SoundIds.display(selected), textWidth), x, y + LINE, ID_COLOR, false);
        graphics.text(font, Text.ellipsize(font, heardLine(selected), textWidth), x, y + 2 * LINE, HEARD_COLOR, false);

        if (skyBlock) {
            extractIslandParts(graphics, font, selected, x, textWidth);
        }
    }

    private void extractIslandParts(GuiGraphicsExtractor graphics, Font font, Identifier selected, int x,
                                    int textWidth) {
        scopeOptions = scopeOptions(selected);
        SoundScope scope = state.scope();
        boolean ownValues = !scope.isEverywhere()
                && EnhancedSoundControl.SOUND_SETTINGS.hasValue(state.mode(), selected, scope);
        Objects.requireNonNull(removeOverrideButton).active = ownValues;

        int top = getTotalY();
        graphics.text(font, Component.translatable("enhancedsoundcontrol.menu.detail.editing"),
                x, top + editingY + (Dropdown.HEIGHT - font.lineHeight) / 2 + 1, LABEL_COLOR, false);

        Component status;
        if (scope.isEverywhere()) {
            status = Component.translatable("enhancedsoundcontrol.menu.detail.status.everywhere");
        } else {
            String island = EnhancedSoundControl.VISITED_ISLANDS.name(scope.island());
            status = ownValues
                    ? Component.translatable("enhancedsoundcontrol.menu.detail.status.own", island)
                    : Component.translatable("enhancedsoundcontrol.menu.detail.status.using_everywhere");
        }
        graphics.text(font, Text.ellipsize(font, status.getString(), textWidth), x, top + statusY,
                ownValues ? OWN_VALUES_COLOR : STATUS_COLOR, false);

        graphics.text(font, Text.ellipsize(font, overridesLine(selected), textWidth), x, top + overridesY,
                STATUS_COLOR, false);
    }

    private String overridesLine(Identifier sound) {
        Set<String> islands = overrides(sound);
        if (islands.isEmpty()) {
            return Component.translatable("enhancedsoundcontrol.menu.detail.overrides.none").getString();
        }
        VisitedIslands visited = EnhancedSoundControl.VISITED_ISLANDS;
        String names = String.join(", ", islands.stream().map(visited::name).sorted().toList());
        return Component.translatable("enhancedsoundcontrol.menu.detail.overrides", names).getString();
    }

    private static String heardLine(Identifier sound) {
        HeardSound heard = EnhancedSoundControl.PLAY_LOG.heard(sound);
        if (heard == null) {
            return Component.translatable("enhancedsoundcontrol.menu.detail.not_heard").getString();
        }
        return Component.translatable("enhancedsoundcontrol.menu.detail.heard",
                PlayDescription.summarize(heard, Minecraft.getInstance().player, Util.getMillis())).getString();
    }
}
