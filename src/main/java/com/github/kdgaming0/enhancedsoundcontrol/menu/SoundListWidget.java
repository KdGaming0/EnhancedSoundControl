package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.daqem.uilib.gui.widget.ScrollContainerWidget;
import com.github.kdgaming0.enhancedsoundcontrol.catalog.CatalogEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.MouseButtonEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * The scrolling list of {@link SoundRow}s. Clicking a row reports its sound through {@code onSelect}.
 */
public class SoundListWidget extends ScrollContainerWidget {

    public static final int SCROLLBAR_WIDTH = 6;
    private static final int SCROLL_ROWS_PER_NOTCH = 2;

    private final Consumer<CatalogEntry> onSelect;
    private List<SoundRow> rows = List.of();

    public SoundListWidget(int width, int height, Consumer<CatalogEntry> onSelect) {
        super(width, height, 0);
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
