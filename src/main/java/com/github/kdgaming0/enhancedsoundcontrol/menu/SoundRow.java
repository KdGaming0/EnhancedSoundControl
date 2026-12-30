package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.github.kdgaming0.enhancedsoundcontrol.catalog.CatalogEntry;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.SoundIds;
import com.github.kdgaming0.enhancedsoundcontrol.heard.HeardSound;
import com.github.kdgaming0.enhancedui.UiText;
import com.github.kdgaming0.enhancedui.UiTheme;
import com.github.kdgaming0.enhancedui.UiTheme.Colors;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static com.github.kdgaming0.enhancedsoundcontrol.menu.SoundMenuScreen.THEME;

/**
 * One sound in the list. The first line has its name, what was changed about it, and when it was heard at the
 * right; the second its category, its id (unless that is the name) and where it was heard. When space runs out,
 * "when" gives way before the name, and the id before "where".
 *
 * <p>Not a widget: {@link SoundListCard} draws the ones in view. The texts are made when a row is first drawn,
 * since most never are.
 */
final class SoundRow {

    static final int HEIGHT = 24;
    /**
     * The right end of a row that can be reset, where its icon is.
     */
    static final int RESET_W = UiTheme.ICON_SIZE + 2;

    private static final int PADDING = 3;
    private static final int TEXT_GAP = 6;
    private static final int LINE_H = 10;
    /**
     * What each text at the left keeps before the ones beside it are cut.
     */
    private static final int MIN_NAME_W = 60;
    private static final int MIN_DETAIL_W = 70;
    /**
     * Less than this of a text at the right says nothing, so it is left out.
     */
    private static final int MIN_END_W = 24;
    private static final String SEPARATOR = " · ";

    private final CatalogEntry entry;
    private @Nullable String searchText;
    private @Nullable Texts texts;

    /**
     * Everything the row shows, cut to fit.
     */
    private static final class Texts {
        final UiText name;
        final UiText detail;
        final UiText summary = new UiText(CommonComponents.EMPTY);
        final UiText when = new UiText(CommonComponents.EMPTY);
        final UiText where = new UiText(CommonComponents.EMPTY);
        final HeardText heard = new HeardText(false);

        Texts(CatalogEntry entry) {
            String name = entry.plainName();
            String id = SoundIds.display(entry.id());
            String category = categoryLabel(entry.categories());
            this.name = new UiText(Component.literal(name));
            this.detail = new UiText(Component.literal(id.equals(name) ? category : category + SEPARATOR + id));
        }
    }

    SoundRow(CatalogEntry entry) {
        this.entry = entry;
    }

    CatalogEntry entry() {
        return entry;
    }

    /**
     * The first category in vanilla's order, with "+1" etc. when the sound plays in more.
     */
    static String categoryLabel(Set<SoundSource> categories) {
        for (SoundSource category : SoundSource.values()) {
            if (categories.contains(category)) {
                String label = SoundListCard.categoryName(category).getString();
                return categories.size() == 1 ? label : label + " "
                        + SoundMenuScreen.text("list.more_categories", categories.size() - 1).getString();
            }
        }
        return "";
    }

    boolean matches(SoundSearch search) {
        if (searchText == null) {
            searchText = SoundSearch.normalize(entry.plainName() + '\n' + entry.id());
        }
        return search.matches(searchText);
    }

    /**
     * @param summary   what was changed about the sound, or empty
     * @param heard     null if it was not heard
     * @param canReset  whether there is a reset icon at the right end
     * @param overReset whether the mouse is over that icon
     */
    void render(GuiGraphicsExtractor graphics, Font font, int x, int y, int w, boolean hovered, boolean selected,
                Component summary, @Nullable HeardSound heard, boolean canReset, boolean overReset) {
        if (texts == null) {
            texts = new Texts(entry);
        }
        Texts shown = texts;
        shown.summary.set(summary);
        shown.when.set(heard != null ? shown.heard.when(heard) : CommonComponents.EMPTY);
        shown.where.set(heard != null ? shown.heard.where(heard) : CommonComponents.EMPTY);

        Colors colors = THEME.colors();
        if (hovered) {
            graphics.fill(x, y, x + w, y + HEIGHT, colors.hoverFill());
        }
        int left = x + PADDING;
        int right = x + w - (canReset ? RESET_W + PADDING : PADDING);
        int firstY = y + (HEIGHT - 2 * LINE_H + 2) / 2;

        int room = right - left;
        int nameRoom = Math.min(MIN_NAME_W, shown.name.fullWidth(font));
        int summaryW = fitEnd(shown.summary, font, room - nameRoom);
        int whenW = fitEnd(shown.when, font, room - nameRoom - summaryW);
        shown.name.fit(font, room - summaryW - whenW);
        int nameColor = selected ? colors.textSelected() : hovered ? colors.textStrong() : colors.text();
        THEME.drawText(graphics, font, shown.name, left, firstY, nameColor);
        if (summaryW > 0) {
            THEME.drawText(graphics, font, shown.summary, left + shown.name.width() + TEXT_GAP, firstY,
                    colors.textStrong());
        }
        drawEnd(graphics, font, shown.when, whenW, right, firstY);

        int whereW = fitEnd(shown.where, font, room - Math.min(MIN_DETAIL_W, shown.detail.fullWidth(font)));
        shown.detail.fit(font, room - whereW);
        THEME.drawText(graphics, font, shown.detail, left, firstY + LINE_H, colors.textMuted());
        drawEnd(graphics, font, shown.where, whereW, right, firstY + LINE_H);

        if (canReset) {
            THEME.drawIcon(graphics, THEME.icon("reset"), x + w - RESET_W, y + (HEIGHT - UiTheme.ICON_SIZE) / 2,
                    overReset ? colors.danger() : colors.textMuted());
        }
    }

    /**
     * Cuts a text beside another one, and returns how much space it takes with the gap, or 0 if it is not shown.
     */
    private static int fitEnd(UiText text, Font font, int room) {
        int fullW = text.fullWidth(font);
        text.fit(font, room - TEXT_GAP);
        return fullW == 0 || (text.isCut() && room - TEXT_GAP < MIN_END_W) ? 0 : text.width() + TEXT_GAP;
    }

    private static void drawEnd(GuiGraphicsExtractor graphics, Font font, UiText text, int space, int right, int y) {
        if (space > 0) {
            THEME.drawText(graphics, font, text, right - text.width(), y, THEME.colors().textMuted());
        }
    }

    /**
     * Everything in the row, if some of it did not fit. Otherwise empty. Call this after {@link #render}.
     */
    List<Component> cutTooltip() {
        List<UiText> all = List.of(texts.name, texts.summary, texts.detail, texts.when, texts.where);
        if (all.stream().noneMatch(UiText::isCut)) {
            return List.of();
        }
        List<Component> lines = new ArrayList<>(all.size());
        for (UiText text : all) {
            if (!text.get().getString().isEmpty()) {
                lines.add(text.get());
            }
        }
        return lines;
    }
}
