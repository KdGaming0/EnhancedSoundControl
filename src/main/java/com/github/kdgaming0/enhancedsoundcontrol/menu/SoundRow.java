package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.daqem.uilib.gui.component.AbstractComponent;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.CatalogEntry;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.SoundIds;
import com.github.kdgaming0.enhancedsoundcontrol.heard.HeardSound;
import com.github.kdgaming0.enhancedsoundcontrol.heard.PlayDescription;
import com.github.kdgaming0.enhancedsoundcontrol.heard.SoundPlay;
import com.github.kdgaming0.enhancedsoundcontrol.ui.Palette;
import com.github.kdgaming0.enhancedsoundcontrol.ui.Pill;
import com.github.kdgaming0.enhancedsoundcontrol.ui.ResetButton;
import com.github.kdgaming0.enhancedsoundcontrol.ui.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl.PLAY_LOG;

/**
 * One sound in the list, two lines:
 * <pre>
 * •  Name [Vol 50%] [2 islands]                 ×12 · 3s ago  ↺
 *    Blocks  entity.minecart.riding        15 blocks W · near Minecart
 * </pre>
 * The dot marks a sound heard in the last moment. Line 1 is the name with its settings badges straight
 * after it, and how often and when it was heard on the right. Line 2 starts with the sound's category,
 * then its id unless that is the name, and says where it last played on the right (nothing for a sound
 * with no position, such as music). Badges are never cut, but those that don't fit beside the name become
 * a "+N" pill; on line 1 "when" gives way before the name, on line 2 the id before where. Hovering a row
 * with cut text or badges shows them whole. Rows in the Edited view also
 * get a reset button.
 *
 * <p>{@link SoundListWidget} draws only the rows in view, and handles clicks on the row itself. A row keeps
 * its fitted text until something in it changes, so a frame costs only the drawing.
 */
public class SoundRow extends AbstractComponent {

    public static final int HEIGHT = 24;

    /**
     * Left of the text: room for the just-played dot.
     */
    private static final int GUTTER = 10;
    private static final int DOT_X = 4;
    private static final int DOT_SIZE = 3;
    private static final int PADDING_X = 4;
    private static final int GAP = 6;
    private static final int FIELD_GAP = 8;
    private static final int PILL_GAP = 3;
    private static final int LINE_1_Y = 4;
    private static final int LINE_2_Y = 14;
    /**
     * The least room the name and the id keep before the text beside them is cut instead.
     */
    private static final int MIN_NAME_WIDTH = 40;
    private static final int MIN_ID_WIDTH = 30;

    /**
     * Shared callbacks from the owning screen, avoiding per-row lambda allocations across the full catalog.
     */
    public interface Host {
        boolean isSelected(Identifier id);

        List<SoundSummary.Badge> badges(Identifier id);
    }

    private final CatalogEntry entry;
    private final Host host;
    private final @Nullable ResetButton resetButton;
    private final String name;
    private @Nullable String id; // made lazily when first drawn: most rows never are
    private boolean showsId;
    private final String category;
    private @Nullable FormattedCharSequence categoryText; // made when first drawn: most rows never are
    private int categoryWidth = -1;
    private @Nullable String searchText;

    private @Nullable Layout layout;
    private int whenCount = -1;
    private @Nullable SoundPlay whenPlay;
    private long whenSeconds = -1;
    private @Nullable String whenCache;
    private @Nullable SoundPlay wherePlay;
    private @Nullable Vec3 whereFrom;
    private int whereWorld = -1;
    private @Nullable String whereCache;

    /**
     * @param host  shared selection and badge lookup from the owning screen
     * @param reset when not null, the row shows a reset button that runs it
     */
    public SoundRow(CatalogEntry entry, int width, Host host, @Nullable Runnable reset) {
        super(0, 0, width, HEIGHT);
        this.entry = entry;
        this.host = host;
        this.name = entry.plainName();
        this.category = categoryLabel(entry.categories());
        if (reset != null) {
            this.resetButton = new ResetButton(width - PADDING_X - ResetButton.SIZE, (HEIGHT - ResetButton.SIZE) / 2,
                    Component.translatable("enhancedsoundcontrol.menu.list.reset_sound"),
                    () -> true,
                    () -> Component.translatable("enhancedsoundcontrol.menu.list.reset_sound.tooltip"),
                    reset);
            addWidget(resetButton);
        } else {
            this.resetButton = null;
        }
    }

    private void ensureDisplayId() {
        if (this.id == null) {
            this.id = SoundIds.display(entry.id());
            this.showsId = !this.id.equals(name); // no subtitle: the name already is the id
        }
    }

    /**
     * Category labels made so far, for {@link #labelLanguage}: there are only a few different ones, and the
     * menu makes a row for every sound each time it opens.
     */
    private static final Map<Set<SoundSource>, String> CATEGORY_LABELS = new HashMap<>();
    private static @Nullable Language labelLanguage;
    private static @Nullable FormattedCharSequence categoryPrefix;
    private static @Nullable FormattedCharSequence idPrefix;

    private static void syncLanguage() {
        Language language = Language.getInstance();
        if (language != labelLanguage) {
            labelLanguage = language;
            CATEGORY_LABELS.clear();
            categoryPrefix = boldLabel("enhancedsoundcontrol.menu.list.category_label");
            idPrefix = boldLabel("enhancedsoundcontrol.menu.list.id_label");
        }
    }

    private static FormattedCharSequence boldLabel(String key) {
        return Component.translatable(key)
                .withStyle(style -> style.withBold(true).withColor(Palette.rgb(Palette.TEXT_SECONDARY)))
                .getVisualOrderText();
    }

    /**
     * The first category in vanilla's order, with "+1" etc. when the sound plays in more.
     */
    static String categoryLabel(Set<SoundSource> categories) {
        syncLanguage();
        String cached = CATEGORY_LABELS.get(categories);
        if (cached != null) {
            return cached;
        }
        Set<SoundSource> key = Set.copyOf(categories);
        String label = makeCategoryLabel(key);
        CATEGORY_LABELS.put(key, label);
        return label;
    }

    private static String makeCategoryLabel(Set<SoundSource> categories) {
        SoundSource first = null;
        for (SoundSource category : SoundSource.values()) {
            if (categories.contains(category)) {
                first = category;
                break;
            }
        }
        if (first == null) {
            return "";
        }
        String label = Component.translatable("enhancedsoundcontrol.menu.category." + first.getName()).getString();
        return categories.size() == 1 ? label : label + " "
                + Component.translatable("enhancedsoundcontrol.menu.list.more_categories", categories.size() - 1)
                .getString();
    }

    /**
     * Called by the list for a row it stops drawing: hides the reset button, which would otherwise stay
     * clickable where the row was last drawn.
     */
    void leaveView() {
        if (resetButton != null) {
            //? if <26.4 {
            resetButton.visible = false;
            //?} else
            //resetButton.setVisible(false);
        }
    }

    public CatalogEntry entry() {
        return entry;
    }

    /**
     * True when this sound is in any of {@code categories}, or when none are given.
     */
    public boolean inAnyCategory(Set<SoundSource> categories) {
        if (categories.isEmpty()) {
            return true;
        }
        for (SoundSource category : entry.categories()) {
            if (categories.contains(category)) {
                return true;
            }
        }
        return false;
    }

    public boolean matches(SoundSearch search) {
        if (search.isEmpty()) {
            return true;
        }
        String text = this.searchText;
        if (text == null) {
            text = SoundSearch.normalize(name + '\n' + entry.id());
            this.searchText = text;
        }
        return search.matches(text);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick,
                                   int parentWidth, int parentHeight) {
        boolean inView = getY() + getHeight() > 0 && getY() < parentHeight;
        if (resetButton != null) {
            //? if <26.4 {
            resetButton.visible = inView;
            //?} else
            //resetButton.setVisible(inView);
        }
        if (!inView) {
            return;
        }

        int x = getTotalX();
        int y = getTotalY();
        int right = x + getWidth();
        int bottom = y + getHeight();
        boolean hovered = isHovered(mouseX, mouseY, parentHeight);

        boolean isSelected = host.isSelected(entry.id());
        if (hovered || isSelected) {
            graphics.fill(x, y, right, bottom, Palette.HOVER);
        }
        if (isSelected) {
            // Light grey, not amber: amber is kept for edited values.
            graphics.outline(x, y, getWidth(), getHeight(), Palette.TEXT_SECONDARY);
        } else {
            graphics.fill(x, bottom - 1, right, bottom, Palette.ROW_LINE);
        }

        Font font = Minecraft.getInstance().font;
        long now = Util.getMillis();
        HeardSound heardSound = PLAY_LOG.heard(entry.id());
        if (heardSound != null && PlayDescription.isJustNow(heardSound, now)) {
            int dotY = y + LINE_1_Y + (font.lineHeight - DOT_SIZE) / 2 - 1;
            graphics.fill(x + DOT_X, dotY, x + DOT_X + DOT_SIZE, dotY + DOT_SIZE, Palette.TEXT_MUTED);
        }

        int left = x + GUTTER;
        int textRight = right - PADDING_X - (resetButton != null ? ResetButton.SIZE + GAP : 0);
        Layout layout = layout(font, heardSound, host.badges(entry.id()), textRight - left, now);

        int line1 = y + LINE_1_Y;
        graphics.text(font, layout.whenText, textRight - layout.whenWidth, line1, Palette.TEXT_MUTED, false);
        graphics.text(font, layout.nameText, left, line1, Palette.TEXT, false);
        drawBadges(graphics, font, layout.badges, layout.badgeWidths, left + layout.nameWidth + GAP, line1);

        int line2 = y + LINE_2_Y;
        syncLanguage();
        if (categoryText == null) {
            categoryText = category.isEmpty() ? FormattedCharSequence.EMPTY
                    : FormattedCharSequence.composite(categoryPrefix,
                    Component.literal(category).withColor(Palette.rgb(Palette.TEXT_MUTED)).getVisualOrderText());
            categoryWidth = font.width(categoryText);
        }
        graphics.text(font, categoryText, left, line2, Palette.TEXT, false);
        graphics.text(font, layout.whereText, textRight - layout.whereWidth, line2, Palette.TEXT_MUTED, false);
        if (showsId && layout.idText != FormattedCharSequence.EMPTY) {
            graphics.text(font, layout.idText, layout.idLeft + left, line2, Palette.TEXT, false);
        }

        boolean overReset = resetButton != null && mouseX >= textRight;
        if (layout.cut && hovered && !overReset) {
            graphics.setComponentTooltipForNextFrame(font, tooltipFor(layout), mouseX, mouseY);
        }
    }

    /**
     * The row's text, fitted to its width. Worked out again only when something in it changes: the heard
     * text (about once a second for a heard sound), the badges (on an edit) or the width.
     */
    private Layout layout(Font font, @Nullable HeardSound heardSound, List<SoundSummary.Badge> rowBadges,
                          int textWidth, long now) {
        String when = heardSound == null ? "" : whenText(heardSound, now);
        String where = heardSound == null ? "" : whereText(heardSound);
        Layout cached = this.layout;
        if (cached != null && cached.fullWhen == when && cached.fullWhere == where
                && cached.fullBadges == rowBadges && cached.textWidth == textWidth) {
            return cached;
        }
        boolean cut = false;

        // Line 1: name, its badges straight after it, and when it was heard on the right. Badges are never
        // cut; the ones that don't fit beside the name's least room become a "+N" pill.
        List<SoundSummary.Badge> shownBadges = fitBadges(font, rowBadges, textWidth - MIN_NAME_WIDTH - GAP);
        boolean badgesCut = shownBadges != rowBadges;
        cut |= badgesCut;
        int badgesWidth = badgesWidth(font, shownBadges);
        int badgesRoom = badgesWidth > 0 ? GAP + badgesWidth : 0;
        String fittedWhen = Text.ellipsize(font, when,
                Math.max(0, textWidth - MIN_NAME_WIDTH - badgesRoom - GAP));
        cut |= !fittedWhen.equals(when);
        int whenWidth = font.width(fittedWhen);
        int nameWidth = textWidth - badgesRoom - (whenWidth > 0 ? whenWidth + GAP : 0);
        String shownName = Text.ellipsize(font, name, Math.max(0, nameWidth));
        cut |= !shownName.equals(name);

        // Line 2: "Category: <cat>"  "Sound ID: <id>"  and where it played on the right. The id gives way first.
        syncLanguage();
        ensureDisplayId();
        if (categoryText == null) {
            categoryText = category.isEmpty() ? FormattedCharSequence.EMPTY
                    : FormattedCharSequence.composite(categoryPrefix,
                    Component.literal(category).withColor(Palette.rgb(Palette.TEXT_MUTED)).getVisualOrderText());
            categoryWidth = font.width(categoryText);
        }
        int idLeft = categoryWidth + (categoryWidth > 0 ? FIELD_GAP : 0);
        int idPrefixWidth = showsId ? font.width(idPrefix) : 0;
        int keptLeft = idLeft + (showsId ? idPrefixWidth + MIN_ID_WIDTH : 0);
        String fittedWhere = Text.ellipsize(font, where, Math.max(0, textWidth - keptLeft - GAP));
        cut |= !fittedWhere.equals(where);
        int whereWidth = font.width(fittedWhere);
        FormattedCharSequence idText = FormattedCharSequence.EMPTY;
        if (showsId) {
            int idValueWidth = textWidth - whereWidth - (whereWidth > 0 ? GAP : 0) - idLeft - idPrefixWidth;
            String shownId = Text.ellipsize(font, id, Math.max(0, idValueWidth));
            cut |= !shownId.equals(id);
            if (!shownId.isEmpty()) {
                idText = FormattedCharSequence.composite(idPrefix,
                        Component.literal(shownId).withColor(Palette.rgb(Palette.TEXT_MUTED)).getVisualOrderText());
            }
        }

        int[] badgeWidths = new int[shownBadges.size()];
        for (int i = 0; i < shownBadges.size(); i++) {
            badgeWidths[i] = Pill.width(font, shownBadges.get(i).text());
        }
        Layout fresh = new Layout(when, where, rowBadges, textWidth, visualOrder(fittedWhen), whenWidth,
                visualOrder(shownName), font.width(shownName), shownBadges, badgeWidths, badgesCut,
                visualOrder(fittedWhere), whereWidth, idText, idLeft, cut);
        this.layout = fresh;
        return fresh;
    }

    /**
     * "×12 · 3s ago", made again only when the count, the last play or the whole seconds since it change
     * (all it depends on), so the same string comes back in between.
     */
    private String whenText(HeardSound heardSound, long now) {
        SoundPlay last = heardSound.last();
        long seconds = (now - last.time()) / 1000;
        if (whenCount != heardSound.count() || whenPlay != last || whenSeconds != seconds || whenCache == null) {
            whenCount = heardSound.count();
            whenPlay = last;
            whenSeconds = seconds;
            whenCache = PlayDescription.when(heardSound, now);
        }
        return whenCache;
    }

    /**
     * Where the last play was, made again only when the play, the player's position or the world change.
     */
    private String whereText(HeardSound heardSound) {
        SoundPlay last = heardSound.last();
        Player player = Minecraft.getInstance().player;
        Vec3 from = player != null ? player.position() : null;
        int world = PLAY_LOG.world();
        if (wherePlay != last || !Objects.equals(whereFrom, from) || whereWorld != world || whereCache == null) {
            wherePlay = last;
            whereFrom = from;
            whereWorld = world;
            whereCache = PlayDescription.describeInList(last, player);
        }
        return whereCache;
    }

    /**
     * One fitted layout of the row's text; {@code full*} and {@code textWidth} are what it was made for.
     */
    private record Layout(String fullWhen, String fullWhere, List<SoundSummary.Badge> fullBadges, int textWidth,
                          FormattedCharSequence whenText, int whenWidth, FormattedCharSequence nameText,
                          int nameWidth, List<SoundSummary.Badge> badges, int[] badgeWidths, boolean badgesCut,
                          FormattedCharSequence whereText, int whereWidth, FormattedCharSequence idText,
                          int idLeft, boolean cut) {
    }

    /**
     * Text ready to draw: drawing a {@code String} reorders it for right-to-left scripts every time.
     */
    private static FormattedCharSequence visualOrder(String text) {
        return Language.getInstance().getVisualOrder(FormattedText.of(text));
    }

    /**
     * The hover tooltip with everything the row cut, whole.
     */
    private List<Component> tooltipFor(Layout layout) {
        List<Component> lines = new ArrayList<>(5);
        lines.add(Component.literal(name));
        if (layout.badgesCut) {
            StringJoiner all = new StringJoiner(" ");
            layout.fullBadges.forEach(badge -> all.add(badge.text()));
            lines.add(Component.literal(all.toString()).withColor(Palette.rgb(Palette.TEXT_SECONDARY)));
        }
        if (!category.isEmpty()) {
            lines.add(Component.translatable("enhancedsoundcontrol.menu.list.category_label")
                    .withStyle(style -> style.withBold(true).withColor(Palette.rgb(Palette.TEXT_SECONDARY)))
                    .append(Component.literal(category).withStyle(style -> style.withBold(false)
                            .withColor(Palette.rgb(Palette.TEXT_MUTED)))));
        }
        if (showsId) {
            lines.add(Component.translatable("enhancedsoundcontrol.menu.list.id_label")
                    .withStyle(style -> style.withBold(true).withColor(Palette.rgb(Palette.TEXT_SECONDARY)))
                    .append(Component.literal(id).withStyle(style -> style.withBold(false)
                            .withColor(Palette.rgb(Palette.TEXT_MUTED)))));
        }
        String heardLine = PlayDescription.join(layout.fullWhen, layout.fullWhere);
        if (!heardLine.isEmpty()) {
            lines.add(Component.literal(heardLine).withColor(Palette.rgb(Palette.TEXT_MUTED)));
        }
        return lines;
    }

    private static int badgesWidth(Font font, List<SoundSummary.Badge> badges) {
        int width = 0;
        for (SoundSummary.Badge badge : badges) {
            width += (width > 0 ? PILL_GAP : 0) + Pill.width(font, badge.text());
        }
        return width;
    }

    /**
     * The badges that fit in {@code maxWidth}: all of them (the same list) when they fit, else the first
     * ones followed by a "+N" pill for the rest, or nothing when not even that fits.
     */
    private static List<SoundSummary.Badge> fitBadges(Font font, List<SoundSummary.Badge> badges, int maxWidth) {
        if (badges.isEmpty() || badgesWidth(font, badges) <= maxWidth) {
            return badges;
        }
        for (int kept = badges.size() - 1; kept >= 0; kept--) {
            List<SoundSummary.Badge> shown = new ArrayList<>(badges.subList(0, kept));
            shown.add(new SoundSummary.Badge(Component.translatable("enhancedsoundcontrol.menu.list.more_badges",
                    badges.size() - kept).getString(), false));
            if (badgesWidth(font, shown) <= maxWidth) {
                return shown;
            }
        }
        return List.of();
    }

    /**
     * Draws the badges left to right from {@code left}.
     */
    private static void drawBadges(GuiGraphicsExtractor graphics, Font font, List<SoundSummary.Badge> badges,
                                   int[] widths, int left, int textY) {
        int x = left;
        for (int i = 0; i < badges.size(); i++) {
            SoundSummary.Badge badge = badges.get(i);
            x += Pill.draw(graphics, font, badge.text(), x, textY, badge.muted(), widths[i]) + PILL_GAP;
        }
    }

    /**
     * Hovered only within the visible part of the container, not where the row is scrolled off.
     */
    private boolean isHovered(int mouseX, int mouseY, int parentHeight) {
        int x = getTotalX();
        int y = getTotalY();
        int viewTop = getParentY();
        return mouseX >= x && mouseX < x + getWidth()
                && mouseY >= Math.max(y, viewTop) && mouseY < Math.min(y + getHeight(), viewTop + parentHeight);
    }
}
