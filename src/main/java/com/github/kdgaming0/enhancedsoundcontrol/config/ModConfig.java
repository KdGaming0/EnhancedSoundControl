package com.github.kdgaming0.enhancedsoundcontrol.config;

import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.menu.SoundMenu;
import com.github.kdgaming0.enhancedsoundcontrol.menu.SoundMenuScreen;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundMode;
import com.mojang.blaze3d.platform.InputConstants;
import eu.midnightdust.lib.config.EntryInfo;
import eu.midnightdust.lib.config.MidnightConfig;
import eu.midnightdust.lib.config.MidnightConfigListWidget;
import eu.midnightdust.lib.config.MidnightConfigScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

import java.util.List;

public class ModConfig extends MidnightConfig {

    @Comment(centered = true)
    public static Comment generalHeader;

    @Entry
    public static boolean modEnabled = true;

    @Entry
    public static boolean silentMode = false;

    @Comment
    public static Comment spacerPlayback;

    @Comment(centered = true)
    public static Comment playbackHeader;

    @Entry
    public static ListedVolumeBase listedVolumeBase = ListedVolumeBase.VANILLA_SLIDERS;

    @Entry
    public static boolean reRollLoopingSounds = true;

    @Entry
    public static boolean hideMutedSubtitles = false;

    @Comment
    public static Comment spacerSoundMenu;

    @Comment(centered = true)
    public static Comment soundMenuHeader;

    @Entry
    public static ModifierKey modifierKey = ModifierKey.LEFT_ALT;

    @Entry
    public static boolean hideMinecraftNamespace = true;

    @Entry(min = 10, max = 50, isSlider = true)
    public static int recentListSize = 20;

    @Hidden
    @Entry
    public static Notice notice = Notice.UNDECIDED;

    @Hidden
    @Entry
    public static int noticeShown = 0;

    public enum Notice {
        UNDECIDED,
        WELCOME,
        UPDATE,
        DONE
    }

    public enum ListedVolumeBase {
        /**
         * 50% is half of what the vanilla Master and category sliders give.
         */
        VANILLA_SLIDERS,
        /**
         * 50% is half of Master; the category sliders are ignored.
         */
        MASTER_ONLY,
        /**
         * 50% is half of full volume, whatever the vanilla sliders say.
         */
        NONE
    }

    public enum ModifierKey {
        NONE(InputConstants.UNKNOWN.getValue()),
        LEFT_ALT(InputConstants.KEY_LALT),
        RIGHT_ALT(InputConstants.KEY_RALT),
        LEFT_SHIFT(InputConstants.KEY_LSHIFT),
        RIGHT_SHIFT(InputConstants.KEY_RSHIFT),
        LEFT_CONTROL(InputConstants.KEY_LCONTROL),
        RIGHT_CONTROL(InputConstants.KEY_RCONTROL);

        private final int keyCode;

        ModifierKey(int keyCode) {
            this.keyCode = keyCode;
        }

        public boolean isHeld() {
            //? if >=26.3 {
            return this == NONE || InputConstants.isKeyDown(keyCode);
            //?} else
            /*return this == NONE || InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), keyCode);*/
        }

        public boolean typesText() {
            return this == NONE || this == LEFT_SHIFT || this == RIGHT_SHIFT || this == RIGHT_ALT;
        }
    }

    @Override
    public void onTabInit(String tabName, MidnightConfigListWidget list, MidnightConfigScreen screen) {
        Button button = Button.builder(Component.translatable("enhancedsoundcontrol.midnightconfig.openSoundMenu"),
                        pressed -> openSoundMenu(screen))
                .bounds(screen.width / 2 - 150, 0, 300, 20)
                .build();
        if (Minecraft.getInstance().level == null) {
            button.active = false;
            button.setTooltip(Tooltip.create(
                    Component.translatable("enhancedsoundcontrol.midnightconfig.openSoundMenu.noWorld")));
        }
        list.addButton(List.of(button), Component.empty(), null);
    }

    private static void openSoundMenu(MidnightConfigScreen screen) {
        for (EntryInfo info : entries.values()) {
            if (info.modid.equals(EnhancedSoundControl.MOD_ID)) {
                info.updateFieldValue();
            }
        }
        MidnightConfig.write(EnhancedSoundControl.MOD_ID);
        screen.onClose();
        if (!(screen.parent instanceof SoundMenuScreen)) {
            SoundMenu.requestOpen();
        }
    }

    public static SoundMode activeMode() {
        return silentMode ? SoundMode.SILENT : SoundMode.NORMAL;
    }

    public static void setActiveMode(SoundMode mode) {
        silentMode = mode == SoundMode.SILENT;
        MidnightConfig.write(EnhancedSoundControl.MOD_ID);
    }
}
