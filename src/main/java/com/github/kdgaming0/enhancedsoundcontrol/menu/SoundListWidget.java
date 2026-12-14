package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.github.kdgaming0.enhancedsoundcontrol.catalog.CatalogEntry;
import com.github.kdgaming0.enhancedsoundcontrol.ui.ThinScrollContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * The scrolling list of {@link SoundRow}s. Clicking a row reports its sound through {@code onSelect}.
 *
 * <p>Rows all have the same height, so only the rows in view are positioned and drawn each frame, and the
 * content height is a multiplication. (UILib's container positions and draws every row each frame and sums
 * their heights through streams several times per frame: with every sound listed that was a third of the
 * frame.) A row that leaves the view hides its reset button, so it can't be clicked where it last was.
 */
public class SoundListWidget extends ThinScrollContainer {

    private static final int SCROLL_ROWS_PER_NOTCH = 2;

    private final Consumer<CatalogEntry> onSelect;
    private List<SoundRow> rows = List.of();
    /**
     * The rows drawn last frame: {@code [shownFirst, shownEnd)}.
     */
    private int shownFirst;
    private int shownEnd;

    public SoundListWidget(int width, int height, Consumer<CatalogEntry> onSelect) {
        super(width, height);
        this.onSelect = onSelect;
    }

    /**
     * Width a row should have so it doesn't run under the scrollbar.
     */
    public int rowWidth() {
        return getWidth() - SCROLLBAR_WIDTH;
    }

    public boolean isEmpty() {
        return rows.isEmpty();
    }

    /**
     * Replaces the shown rows.
     */
    public void setRows(List<SoundRow> rows) {
        this.rows = rows;
        clearComponents();
        addComponents(rows);
        uilib$updateParentPosition(uilib$getParentX(), uilib$getParentY());
        for (SoundRow row : rows) {
            row.leaveView(); // until drawn, so none can be clicked at its unset position
        }
        shownFirst = 0;
        shownEnd = 0;
    }

    @Override
    protected int contentHeight() {
        return rows.size() * SoundRow.HEIGHT;
    }

    @Override
            //? if <26.4 {
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                            float partialTick) {
        //?} else {
    /*protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
    *///?}
        graphics.nextStratum();
        graphics.enableScissor(getX(), getY(), getX() + width, getY() + height);
        int scroll = (int) scrollAmount();
        int first = Math.clamp(scroll / SoundRow.HEIGHT, 0, rows.size());
        int end = Math.min(rows.size(), (scroll + height) / SoundRow.HEIGHT + 1);
        for (int i = shownFirst; i < Math.min(shownEnd, rows.size()); i++) {
            if (i < first || i >= end) {
                rows.get(i).leaveView();
            }
        }
        for (int i = first; i < end; i++) {
            SoundRow row = rows.get(i);
            row.setY(i * SoundRow.HEIGHT - scroll);
            row.extractRenderStateBase(graphics, mouseX, mouseY, partialTick, width, height);
        }
        shownFirst = first;
        shownEnd = end;
        graphics.disableScissor();
        //? if <26.4 {
        extractScrollbar(graphics, mouseX, mouseY);
        //?} else
        //extractScrollbar(graphics);
    }

    @Override
    protected double scrollRate() {
        return SoundRow.HEIGHT * SCROLL_ROWS_PER_NOTCH;
    }

    @Override
    public boolean mouseClicked(@NotNull MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        if (!isValidClickButton(event.buttonInfo()) || !isMouseOver(event.x(), event.y())) {
            return false;
        }
        SoundRow row = rowAt(event.y());
        if (row == null) {
            return false;
        }
        onSelect.accept(row.entry());
        playDownSound(Minecraft.getInstance().getSoundManager());
        return true;
    }

    private @Nullable SoundRow rowAt(double mouseY) {
        int index = (int) ((mouseY - getY() + scrollAmount()) / SoundRow.HEIGHT);
        return index >= 0 && index < rows.size() ? rows.get(index) : null;
    }
}
