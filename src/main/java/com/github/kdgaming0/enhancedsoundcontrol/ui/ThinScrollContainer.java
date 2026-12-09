package com.github.kdgaming0.enhancedsoundcontrol.ui;

import com.daqem.uilib.gui.widget.ScrollContainerWidget;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import org.jetbrains.annotations.NotNull;

/**
 * A UILib scroll container whose scrollbar is a thin grey thumb with no track; the strip it can be grabbed
 * by stays the full {@link #SCROLLBAR_WIDTH}. Clicks outside its bounds are ignored, so a widget scrolled
 * out of view can't be clicked where it would be.
 */
public class ThinScrollContainer extends ScrollContainerWidget {

    public static final int SCROLLBAR_WIDTH = 6;
    private static final int THUMB_WIDTH = 2;
    private boolean dragging;

    public ThinScrollContainer(int width, int height) {
        super(width, height, 0);
    }

    @Override
    protected void extractScrollbar(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (!scrollable()) {
            return;
        }
        boolean over = isOverScrollbar(mouseX, mouseY);
        int x = scrollBarX() + (scrollbarWidth() - THUMB_WIDTH) / 2;
        int y = scrollBarY();
        graphics.fill(x, y, x + THUMB_WIDTH, y + scrollerHeight(),
                over || dragging ? Palette.SCROLL_THUMB_ACTIVE : Palette.SCROLL_THUMB);
        if (over) {
            graphics.requestCursor(dragging ? CursorTypes.RESIZE_NS : CursorTypes.POINTING_HAND);
        }
    }

    @Override
    public boolean updateScrolling(@NotNull MouseButtonEvent event) {
        dragging = super.updateScrolling(event);
        return dragging;
    }

    @Override
    public void onRelease(@NotNull MouseButtonEvent event) {
        dragging = false;
        super.onRelease(event);
    }

    @Override
    public boolean mouseClicked(@NotNull MouseButtonEvent event, boolean doubleClick) {
        return isMouseOver(event.x(), event.y()) && super.mouseClicked(event, doubleClick);
    }
}
