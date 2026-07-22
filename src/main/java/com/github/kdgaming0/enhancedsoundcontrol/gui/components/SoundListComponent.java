package com.github.kdgaming0.enhancedsoundcontrol.gui.components;

import com.daqem.uilib.api.component.IComponent;
import com.daqem.uilib.gui.component.EmptyComponent;
import com.daqem.uilib.gui.widget.ScrollContainerWidget;

import java.util.List;

/**
 * Vertical scroll list of rows; preserves scroll position across rebuilds.
 */
public class SoundListComponent extends EmptyComponent {

    private static final int SCROLLBAR_RESERVE = 8;

    private final ScrollContainerWidget scroll;

    public SoundListComponent(int width, int height) {
        super(0, 0, width, height);
        this.scroll = new ScrollContainerWidget(width, height, 1);
        this.addWidget(scroll);
    }

    /**
     * Replaces all rows, keeping the current scroll position when possible.
     */
    public void setRows(List<? extends IComponent> rows) {
        double previousScroll = scroll.scrollAmount();
        scroll.clearComponents();
        scroll.addComponents(rows);
        scroll.setScrollAmount(previousScroll);
        positionUpdated();
    }

    /**
     * Width rows should use so they stay clear of the scrollbar.
     */
    public int rowWidth() {
        return getWidth() - SCROLLBAR_RESERVE;
    }

    public boolean isEmpty() {
        return scroll.getComponents().isEmpty();
    }
}
