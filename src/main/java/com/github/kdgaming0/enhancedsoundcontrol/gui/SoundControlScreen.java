package com.github.kdgaming0.enhancedsoundcontrol.gui;

import com.daqem.uilib.gui.AbstractScreen;
import com.daqem.uilib.gui.background.BlurredBackground;
import com.daqem.uilib.gui.component.AbstractComponent;
import com.daqem.uilib.gui.component.EmptyComponent;
import com.daqem.uilib.gui.widget.ButtonWidget;
import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.gui.components.*;
import com.github.kdgaming0.enhancedsoundcontrol.sound.SoundTweaks;
import eu.midnightdust.lib.config.MidnightConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.EnumMap;
import java.util.Map;

/**
 * Full-screen sound menu styled like modern vanilla in-world screens.
 */
public class SoundControlScreen extends AbstractScreen {

    private static final int HEADER_HEIGHT = 24;
    private static final int MAX_CONTENT_WIDTH = 540;
    private static final int MAX_TABS_WIDTH = 400;
    private static final int SIDE_RESERVE = 112;

    private final SoundControlState state = SoundControlState.shared();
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
        state.onScreenOpened();
    }

    @Override
    public void init() {
        int footerHeight = SoundEditPanel.panelHeight() + 8;
        this.contentWidth = Math.min(MAX_CONTENT_WIDTH, this.width - 24);
        this.contentX = (this.width - contentWidth) / 2;
        this.contentTop = HEADER_HEIGHT + 8;
        this.listBgTop = contentTop + ListTabComponent.LIST_OFFSET;
        this.footerTop = this.height - footerHeight;
        this.tabsWidth = Math.clamp(this.width - 2 * SIDE_RESERVE, 120, MAX_TABS_WIDTH);
        this.tabsX = (this.width - tabsWidth) / 2;

        this.addComponent(new Chrome());
        buildTabButtons();

        ButtonWidget settingsButton = new ButtonWidget(this.width - 98, 2, 70, 20,
                Component.literal("Settings"), button -> Minecraft.getInstance().setScreen(
                MidnightConfig.getScreen(this, EnhancedSoundControl.MOD_ID)));
        this.addWidget(settingsButton);
        ButtonWidget closeButton = new ButtonWidget(this.width - 24, 2, 20, 20,
                Component.literal("\u2715"), button -> this.onClose());
        closeButton.setTooltip(Tooltip.create(Component.literal("Close")));
        this.addWidget(closeButton);

        this.contentHost = new EmptyComponent(contentX, contentTop,
                contentWidth, footerTop - contentTop - 4);
        this.addComponent(contentHost);

        this.editPanel = new SoundEditPanel(contentWidth, state,
                () -> toggleSheet(SoundControlState.Sheet.ISLAND_EDITOR));
        this.editPanel.setX(contentX);
        this.editPanel.setY(footerTop + 6);
        this.addComponent(editPanel);

        rebuildContent();

        super.init();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        SoundTweaks.saveIfDirty();
        super.removed();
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

    private void toggleSheet(SoundControlState.Sheet sheet) {
        if (state.getSelectedId() == null) return;
        state.setSheet(state.getSheet() == sheet ? SoundControlState.Sheet.NONE : sheet);
        rebuildContent();
    }

    private void closeSheet() {
        state.setSheet(SoundControlState.Sheet.NONE);
        rebuildContent();
    }

    private void openCopySheet() {
        state.setSheet(SoundControlState.Sheet.COPY_PICKER);
        rebuildContent();
    }

    /**
     * The copy sheet returns to the island editor it was opened from, not the sound list.
     */
    private void backToIslandEditor() {
        state.setSheet(SoundControlState.Sheet.ISLAND_EDITOR);
        rebuildContent();
    }

    private void rebuildContent() {
        contentHost.clear();
        switch (state.getSheet()) {
            case ISLAND_EDITOR -> contentHost.addComponent(new IslandEditorComponent(
                    contentHost.getWidth(), contentHost.getHeight(), state,
                    this::closeSheet, this::openCopySheet));
            case COPY_PICKER -> contentHost.addComponent(new CopyIslandsComponent(
                    contentHost.getWidth(), contentHost.getHeight(), state, this::backToIslandEditor));
            case NONE -> contentHost.addComponent(new ListTabComponent(
                    contentHost.getWidth(), contentHost.getHeight(), state));
        }
        contentHost.positionUpdated();
    }

    /**
     * Vanilla screen chrome: header/footer fills, separators and the tiled list background.
     */
    private final class Chrome extends AbstractComponent {

        // Identifier construction validates every character; resolve the six
        // possible textures once instead of per frame.
        private static final Identifier HEADER_SEP =
                Identifier.withDefaultNamespace("textures/gui/header_separator.png");
        private static final Identifier HEADER_SEP_INWORLD =
                Identifier.withDefaultNamespace("textures/gui/inworld_header_separator.png");
        private static final Identifier FOOTER_SEP =
                Identifier.withDefaultNamespace("textures/gui/footer_separator.png");
        private static final Identifier FOOTER_SEP_INWORLD =
                Identifier.withDefaultNamespace("textures/gui/inworld_footer_separator.png");
        private static final Identifier LIST_BG =
                Identifier.withDefaultNamespace("textures/gui/menu_list_background.png");
        private static final Identifier LIST_BG_INWORLD =
                Identifier.withDefaultNamespace("textures/gui/inworld_menu_list_background.png");

        Chrome() {
            super(0, 0, SoundControlScreen.this.width, SoundControlScreen.this.height);
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY,
                                       float partialTick, int parentWidth, int parentHeight) {
            int w = SoundControlScreen.this.width;
            boolean inWorld = Minecraft.getInstance().level != null;

            guiGraphics.text(Minecraft.getInstance().font, "Sound Control", 8, 8, 0xFFFFFFFF, true);

            int tabWidth = tabsWidth / tabButtons.size();
            int selectedX = tabsX + state.getTab().ordinal() * tabWidth;
            Identifier headerSep = inWorld ? HEADER_SEP_INWORLD : HEADER_SEP;
            separator(guiGraphics, headerSep, 0, selectedX, HEADER_HEIGHT - 2);
            separator(guiGraphics, headerSep, selectedX + tabWidth, w, HEADER_HEIGHT - 2);

            guiGraphics.blit(inWorld ? LIST_BG_INWORLD : LIST_BG, 0, listBgTop, w, footerTop,
                    0.0F, w / 32.0F, 0.0F, (footerTop - listBgTop) / 32.0F);
            separator(guiGraphics, headerSep, 0, w, listBgTop - 2);
            separator(guiGraphics, inWorld ? FOOTER_SEP_INWORLD : FOOTER_SEP, 0, w, footerTop);
        }

        private void separator(GuiGraphicsExtractor guiGraphics, Identifier texture, int x0, int x1, int y) {
            if (x1 > x0) {
                guiGraphics.blit(texture, x0, y, x1, y + 2, 0.0F, (x1 - x0) / 32.0F, 0.0F, 1.0F);
            }
        }
    }
}