package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.daqem.uilib.gui.component.AbstractComponent;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.CatalogEntry;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.SoundIds;
import com.github.kdgaming0.enhancedsoundcontrol.ui.ResetButton;
import com.github.kdgaming0.enhancedsoundcontrol.ui.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * One sound in the list: its name with its id underneath, and on the right a summary of its settings
 * ("Vol 50% · Freq 10%"). Rows in the Edited view also get a reset button.
 *
 * <p>The scroll container lays out and draws every row every frame, so a row that is scrolled out of
 * view returns before drawing anything; only the few visible rows cost text rendering. Clicks on the
 * row itself are handled by {@link SoundListWidget}.
 */
public class SoundRow extends AbstractComponent {

    public static final int HEIGHT = 22;

    private static final int PADDING_X = 4;
    private static final int GAP = 6;
    private static final int NAME_Y = 3;
    private static final int ID_Y = 12;
    private static final int NAME_COLOR = 0xFFFFFFFF;
    private static final int ID_COLOR = 0xFF808080;
    private static final int SUMMARY_COLOR = 0xFFFFD35C;
    private static final int HEARD_COLOR = 0xFFA0A0A0;
    /**
     * The heard line may take at most this share of the row, so the id keeps some room.
     */
    private static final float HEARD_MAX_SHARE = 0.6F;
    private static final int HOVER_FILL = 0x20FFFFFF;
    private static final int SELECTED_FILL = 0x40FFFFFF;
    private static final int SELECTED_MARK = 0xFFFFFFFF;

    private final CatalogEntry entry;
    private final BooleanSupplier selected;
    private final Supplier<String> summary;
    private final Supplier<String> heard;
    private final @Nullable ResetButton resetButton;
    private final String name;
    private final String id;
    private final String searchText;

    private String nameFittedFor;
    private int nameFittedWidth = -1;
    private String fittedName;
    private String idFittedFor;
    private int idFittedWidth = -1;
    private String fittedId;

    /**
     * @param summary the settings summary beside the name, empty for an unedited sound
     * @param heard   when and where it was heard, beside the id; empty to show none
     * @param reset   when not null, the row shows a reset button that runs it
     */
    public SoundRow(CatalogEntry entry, int width, BooleanSupplier selected, Supplier<String> summary,
                    Supplier<String> heard, @Nullable Runnable reset) {
        super(0, 0, width, HEIGHT);
        this.entry = entry;
        this.selected = selected;
        this.summary = summary;
        this.heard = heard;
        this.name = entry.name().getString();
        this.id = SoundIds.display(entry.id());
        this.searchText = SoundSearch.normalize(name + '\n' + entry.id());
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
        return search.matches(searchText);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick,
                                   int parentWidth, int parentHeight) {
        boolean inView = getY() + getHeight() > 0 && getY() < parentHeight;
        if (resetButton != null) {
            resetButton.visible = inView;
        }
        if (!inView) {
            return;
        }

        int x = getTotalX();
        int y = getTotalY();
        int right = x + getWidth();
        int bottom = y + getHeight();

        if (selected.getAsBoolean()) {
            graphics.fill(x, y, right, bottom, SELECTED_FILL);
            graphics.fill(x, y, x + 2, bottom, SELECTED_MARK);
        } else if (isHovered(mouseX, mouseY, parentHeight)) {
            graphics.fill(x, y, right, bottom, HOVER_FILL);
        }

        Font font = Minecraft.getInstance().font;
        int left = x + PADDING_X;
        int textRight = right - PADDING_X - (resetButton != null ? ResetButton.SIZE + GAP : 0);

        String summaryText = summary.get();
        int summaryWidth = summaryText.isEmpty() ? 0 : font.width(summaryText);
        int nameWidth = textRight - summaryWidth - (summaryWidth > 0 ? GAP : 0) - left;
        if (nameWidth != nameFittedWidth || !summaryText.equals(nameFittedFor)) {
            nameFittedFor = summaryText;
            nameFittedWidth = nameWidth;
            fittedName = Text.ellipsize(font, name, nameWidth);
        }
        graphics.text(font, fittedName, left, y + NAME_Y, NAME_COLOR, false);
        if (summaryWidth > 0) {
            graphics.text(font, summaryText, textRight - summaryWidth, y + NAME_Y, SUMMARY_COLOR, false);
        }

        String heardText = Text.ellipsize(font, heard.get(), (int) ((textRight - left) * HEARD_MAX_SHARE));
        int heardWidth = heardText.isEmpty() ? 0 : font.width(heardText);
        int idWidth = textRight - heardWidth - (heardWidth > 0 ? GAP : 0) - left;
        if (idWidth != idFittedWidth || !heardText.equals(idFittedFor)) {
            idFittedFor = heardText;
            idFittedWidth = idWidth;
            fittedId = Text.ellipsize(font, id, idWidth);
        }
        graphics.text(font, fittedId, left, y + ID_Y, ID_COLOR, false);
        if (heardWidth > 0) {
            graphics.text(font, heardText, textRight - heardWidth, y + ID_Y, HEARD_COLOR, false);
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
