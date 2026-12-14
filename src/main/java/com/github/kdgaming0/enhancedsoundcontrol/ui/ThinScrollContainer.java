package com.github.kdgaming0.enhancedsoundcontrol.ui;

import com.daqem.uilib.gui.widget.ScrollContainerWidget;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.MouseButtonEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A UILib scroll container whose scrollbar is a thin grey thumb with no track; the strip it can be grabbed
 * by stays the full {@link #SCROLLBAR_WIDTH}. Clicks outside its bounds are ignored, so a widget scrolled
 * out of view can't be clicked where it would be. Focusing the child that already has focus does nothing
 * (see {@link #setFocused(GuiEventListener)}).
 *
 * <p>Its content starts a new GUI stratum: vanilla checks each new element against every earlier element of
 * the same stratum for overlap, so one big stratum for the whole screen costs time that grows with the
 * square of what's drawn. Later strata draw on top, which is the order things are drawn in anyway.
 */
public class ThinScrollContainer extends ScrollContainerWidget {

    public static final int SCROLLBAR_WIDTH = 6;
    private static final int THUMB_WIDTH = 2;
    private boolean dragging;

    public ThinScrollContainer(int width, int height) {
        super(width, height, 0);
    }

    @Override
            //? if <26.4 {
    protected void extractWidgetRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                            float partialTick) {
        graphics.nextStratum();
        super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTick);
    }
    //?} else {
    /*protected void extractWidgetRenderState(@NotNull GuiGraphicsExtractor graphics) {
        graphics.nextStratum();
        super.extractWidgetRenderState(graphics);
    }
    *///?}

    @Override
            //? if <26.4 {
    protected void extractScrollbar(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        //?} else {
    /*protected void extractScrollbar(@NotNull GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
    *///?}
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

    /**
     * Vanilla's container unfocuses and refocuses a child that is focused again, unlike a screen. Every
     * click on a child focuses it, so a {@link Dropdown} (which closes when it loses focus) would open and
     * close again on the same click once it had focus.
     */
    @Override
    public void setFocused(@Nullable GuiEventListener focused) {
        if (focused != getFocused()) {
            super.setFocused(focused);
        }
    }
}
