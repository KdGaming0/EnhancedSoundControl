package com.github.kdgaming0.enhancedsoundcontrol.gui;

import com.daqem.uilib.gui.AbstractScreen;
import com.daqem.uilib.gui.background.BlurredBackground;
import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.component.EmptyComponent;
import com.daqem.uilib.gui.widget.ButtonWidget;
import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.gui.components.ListTabComponent;
import com.github.kdgaming0.enhancedsoundcontrol.gui.components.SoundEditPanel;
import com.github.kdgaming0.enhancedsoundcontrol.gui.components.TabButtonWidget;
import eu.midnightdust.lib.config.MidnightConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.EnumMap;
import java.util.Map;

/**
 * Full-screen sound menu styled like modern vanilla in-world screens: vanilla
 * tab sprites on a blurred header, a tiled list background framed by separator
 * lines, and a blurred footer holding the edit panel. Settings open MidnightLib.
 */
public class SoundControlScreen extends AbstractScreen {

    private static final int HEADER_HEIGHT = 24;
    private static final int FOOTER_HEIGHT = SoundEditPanel.PANEL_HEIGHT + 8;
    private static final int MAX_CONTENT_WIDTH = 540;
    private static final int MAX_TABS_WIDTH = 400;

    private final SoundControlState state = new SoundControlState();
    private final Map<SoundControlState.Tab, TabButtonWidget> tabButtons =
            new EnumMap<>(SoundControlState.Tab.class);

    private int contentX;
    private int contentWidth;
    private int contentTop;
    private int listBgTop;
    private int footerTop;
    private int tabsX;
    private int tabsWidth;

    private EmptyComponent contentHost;
    private SoundEditPanel editPanel;

    public SoundControlScreen() {
        super(Component.literal("Sound Control"));
        this.setBackground(new BlurredBackground());
    }

    @Override
    public void init() {
        this.contentWidth = Math.min(MAX_CONTENT_WIDTH, this.width - 24);
        this.contentX = (this.width - contentWidth) / 2;
        this.contentTop = HEADER_HEIGHT + 8;
        this.listBgTop = contentTop + ListTabComponent.LIST_OFFSET;
        this.footerTop = this.height - FOOTER_HEIGHT;
        this.tabsWidth = Math.min(MAX_TABS_WIDTH, this.width - 180);
        this.tabsX = (this.width - tabsWidth) / 2;

        this.addComponent(new Chrome());
        buildTabButtons();

        this.addWidget(new ButtonWidget(this.width - 76, 2, 70, 20,
                Component.literal("Settings"), button -> Minecraft.getInstance().setScreen(
                MidnightConfig.getScreen(this, EnhancedSoundControl.MOD_ID))));

        this.contentHost = new EmptyComponent(contentX, contentTop,
                contentWidth, footerTop - contentTop - 4);
        this.addComponent(contentHost);

        this.editPanel = new SoundEditPanel(contentWidth, state);
        this.editPanel.setX(contentX);
        this.editPanel.setY(footerTop + 6);
        this.addComponent(editPanel);

        rebuildContent();

        super.init();
    }

    @Override
    public boolean isPauseScreen() {
        // The menu must stay open (and live-updating) while the game runs.
        return false;
    }

    private void buildTabButtons() {
        SoundControlState.Tab[] tabs = SoundControlState.Tab.values();
        int tabWidth = tabsWidth / tabs.length;
        tabButtons.clear();
        int x = tabsX;
        for (SoundControlState.Tab tab : tabs) {
            TabButtonWidget button = new TabButtonWidget(x, 0, tabWidth, HEADER_HEIGHT,
                    Component.literal(tab.label()), b -> switchTab(tab));
            button.setSelected(tab == state.getTab());
            tabButtons.put(tab, button);
            this.addWidget(button);
            x += tabWidth;
        }
    }

    private void switchTab(SoundControlState.Tab tab) {
        if (state.getTab() == tab) return;
        state.setTab(tab);
        tabButtons.forEach((t, button) -> button.setSelected(t == tab));
        rebuildContent();
    }

    private void rebuildContent() {
        contentHost.clear();
        contentHost.addComponent(new ListTabComponent(
                contentHost.getWidth(), contentHost.getHeight(), state));
        contentHost.positionUpdated();
    }

    /** Vanilla screen chrome: header/footer fills, separators and the tiled list background. */
    private final class Chrome extends AbstractComponent {

        Chrome() {
            super(0, 0, SoundControlScreen.this.width, SoundControlScreen.this.height);
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY,
                                       float partialTick, int parentWidth, int parentHeight) {
            int w = SoundControlScreen.this.width;
            boolean inWorld = Minecraft.getInstance().level != null;

            guiGraphics.text(Minecraft.getInstance().font, "Sound Control", 8, 8, 0xFFFFFFFF, true);

            int tabWidth = tabsWidth / SoundControlState.Tab.values().length;
            int selectedX = tabsX + state.getTab().ordinal() * tabWidth;
            Identifier headerSep = tex(inWorld, "header_separator");
            separator(guiGraphics, headerSep, 0, selectedX, HEADER_HEIGHT - 2);
            separator(guiGraphics, headerSep, selectedX + tabWidth, w, HEADER_HEIGHT - 2);

            // Tiled list background with separators on both edges.
            Identifier listBg = tex(inWorld, "menu_list_background");
            guiGraphics.blit(listBg, 0, listBgTop, w, footerTop,
                    0.0F, w / 32.0F, 0.0F, (footerTop - listBgTop) / 32.0F);
            separator(guiGraphics, tex(inWorld, "header_separator"), 0, w, listBgTop - 2);
            separator(guiGraphics, tex(inWorld, "footer_separator"), 0, w, footerTop);
        }

        private void separator(GuiGraphicsExtractor guiGraphics, Identifier texture, int x0, int x1, int y) {
            if (x1 > x0) {
                guiGraphics.blit(texture, x0, y, x1, y + 2, 0.0F, (x1 - x0) / 32.0F, 0.0F, 1.0F);
            }
        }

        private Identifier tex(boolean inWorld, String name) {
            return Identifier.withDefaultNamespace(
                    "textures/gui/" + (inWorld ? "inworld_" + name : name) + ".png");
        }
    }
}