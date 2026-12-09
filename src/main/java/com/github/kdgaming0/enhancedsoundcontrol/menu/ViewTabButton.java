package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.daqem.uilib.api.widget.IWidget;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.tabs.GridLayoutTab;
import net.minecraft.client.gui.components.tabs.MenuTabBar;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

/**
 * A vanilla menu tab for one {@link SoundView}. Vanilla tab buttons are selected by their tab bar
 * when they take focus; these stand alone in the list column, so they select on click or Enter.
 */
public class ViewTabButton extends MenuTabBar.MenuTabButton implements IWidget {

    public static final int HEIGHT = 24;

    private final TabManager tabManager;
    private final ViewTab viewTab;

    public ViewTabButton(TabManager tabManager, ViewTab tab, int x, int y, int width) {
        super(tabManager, tab, width, HEIGHT);
        this.tabManager = tabManager;
        this.viewTab = tab;
        setPosition(x, y);
    }

    @Override
    protected void extractWidgetRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                            float partialTick) {
        setMessage(viewTab.getTabTitle()); // the Edited count changes while the menu is open
        super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClick(@NotNull MouseButtonEvent event, boolean doubleClick) {
        tabManager.setCurrentTab(viewTab, true);
    }

    @Override
    public boolean keyPressed(@NotNull KeyEvent event) {
        if (isActive() && (event.isSelection() || event.isConfirmation())) {
            tabManager.setCurrentTab(viewTab, true);
            return true;
        }
        return false;
    }

    /**
     * A tab with no content of its own: the list below it changes with the selected view.
     */
    public static final class ViewTab extends GridLayoutTab {

        private final SoundView view;
        private final Supplier<Component> title;

        public ViewTab(SoundView view, Supplier<Component> title) {
            super(title.get());
            this.view = view;
            this.title = title;
        }

        public SoundView view() {
            return view;
        }

        @Override
        public @NotNull Component getTabTitle() {
            return title.get();
        }
    }
}
