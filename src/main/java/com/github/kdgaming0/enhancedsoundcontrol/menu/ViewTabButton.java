package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.daqem.uilib.api.widget.IWidget;
import com.github.kdgaming0.enhancedsoundcontrol.ui.Palette;
import com.github.kdgaming0.enhancedsoundcontrol.ui.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.tabs.GridLayoutTab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

//? if >=26.2 {
import net.minecraft.client.gui.components.tabs.MenuTabBar;
//?} else
//import net.minecraft.client.gui.components.TabButton;

/**
 * A flat tab for one {@link SoundView}: text only, the selected tab underlined in white, a
 * hovered or focused one with a faint underline. Selection stays vanilla's ({@link TabManager}); only the
 * drawing is replaced. Vanilla tab buttons are selected by their tab bar when they take focus; these stand
 * alone in the list column, so they select on click or Enter.
 */
//? if >=26.2 {
public class ViewTabButton extends MenuTabBar.MenuTabButton implements IWidget {
//?} else
//public class ViewTabButton extends TabButton implements IWidget {

    public static final int HEIGHT = 16;
    /**
     * Space on each side of the label; the underline spans only the label.
     */
    public static final int PADDING_X = 4;

    private static final int SELECTED_UNDERLINE = 2;
    private static final int FOCUS_UNDERLINE = 1;

    private final TabManager tabManager;
    private final ViewTab viewTab;

    public ViewTabButton(TabManager tabManager, ViewTab tab, int x, int y, int width) {
        //? if <26.4 {
        super(tabManager, tab, width, HEIGHT);
        //?} else
        //super(tabManager, tab, width, HEIGHT, tab.getTabTitle());
        this.tabManager = tabManager;
        this.viewTab = tab;
        setPosition(x, y);
    }

    @Override
            //? if <26.4 {
    public void extractWidgetRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                         float partialTick) {
        //?} else
        //public void extractWidgetRenderState(@NotNull GuiGraphicsExtractor graphics) {
        Component title = viewTab.getTabTitle();
        if (title != getMessage()) {
            setMessage(title); // the Edited count changes while the menu is open
        }
        Font font = Minecraft.getInstance().font;
        boolean selected = isSelected();
        boolean hot = isHoveredOrFocused();

        int textX = getX() + PADDING_X;
        int textY = getY() + (getHeight() - SELECTED_UNDERLINE - font.lineHeight) / 2 + 1;
        int color = selected || hot ? Palette.TEXT : Palette.TEXT_MUTED;
        int room = getWidth() - 2 * PADDING_X;
        int textWidth = font.width(getMessage());
        if (textWidth <= room) {
            graphics.text(font, getMessage(), textX, textY, color, true);
        } else {
            String cut = Text.ellipsize(font, getMessage().getString(), room);
            graphics.text(font, cut, textX, textY, color, true);
            textWidth = font.width(cut);
        }

        int underlineRight = Math.min(textX + textWidth, getRight() - PADDING_X);
        int bottom = getBottom();
        if (selected) {
            graphics.fill(textX, bottom - SELECTED_UNDERLINE, underlineRight, bottom, Palette.TEXT);
        } else if (hot) {
            graphics.fill(textX, bottom - FOCUS_UNDERLINE, underlineRight, bottom, Palette.TEXT_FAINT);
        }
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
            //? if <26.4 {
            super(title.get());
            //?} else
            //super();
            this.view = view;
            this.title = title;
        }

        public SoundView view() {
            return view;
        }

        //? if <26.4
        @Override
        public @NotNull Component getTabTitle() {
            return title.get();
        }
    }
}
