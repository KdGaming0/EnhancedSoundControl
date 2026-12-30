package com.github.kdgaming0.enhancedsoundcontrol.config;

import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.menu.SoundMenu;
import com.github.kdgaming0.enhancedsoundcontrol.menu.SoundMenuScreen;
import com.github.kdgaming0.enhancedsoundcontrol.settings.SoundMode;
import com.github.kdgaming0.enhancedui.UiThemeMode;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import eu.midnightdust.lib.config.EntryInfo;
import eu.midnightdust.lib.config.MidnightConfig;
import eu.midnightdust.lib.config.MidnightConfigListWidget;
import eu.midnightdust.lib.config.MidnightConfigScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

public class ModConfig extends MidnightConfig {

    @Comment(centered = true)
    public static Comment generalHeader;

    @Entry
    public static boolean modEnabled = true;

    @Entry
    public static SoundMode soundMode = SoundMode.NORMAL;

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
    public static UiThemeMode menuTheme = UiThemeMode.TRANSPARENT;

    @Entry
    public static ModifierKey modifierKey = ModifierKey.LEFT_ALT;

    @Entry
    public static boolean hideMinecraftNamespace = true;

    @Entry(min = 10, max = 50, isSlider = true)
    public static int recentListSize = 20;

    @Entry(min = 5, max = 60, isSlider = true)
    public static int showInWorldDuration = 15;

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
            //return this == NONE || InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), keyCode);
        }

        public boolean typesText() {
            return this == NONE || this == LEFT_SHIFT || this == RIGHT_SHIFT || this == RIGHT_ALT;
        }
    }

    /**
     * Gson loads a name it does not know as null, such as after a typo or from another version of the mod. Those
     * settings go back to their default.
     */
    @Override
    public void loadValuesFromJson() {
        super.loadValuesFromJson();
        soundMode = Objects.requireNonNullElse(soundMode, SoundMode.NORMAL);
        listedVolumeBase = Objects.requireNonNullElse(listedVolumeBase, ListedVolumeBase.VANILLA_SLIDERS);
        menuTheme = Objects.requireNonNullElse(menuTheme, UiThemeMode.TRANSPARENT);
        modifierKey = Objects.requireNonNullElse(modifierKey, ModifierKey.LEFT_ALT);
        notice = Objects.requireNonNullElse(notice, Notice.UNDECIDED);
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

    /**
     * Loads {@code file}, turning on Silent mode if it is a pre-1.0 config with {@code "silentMode": true}. 1.0 saves
     * {@link #soundMode} instead, so the old key is ignored on load and gone after the first save.
     */
    public static void register(Path file) {
        boolean preReleaseSilent = preReleaseSilentMode(file);
        MidnightConfig.register(EnhancedSoundControl.MOD_ID, ModConfig.class);
        if (preReleaseSilent) {
            setActiveMode(SoundMode.SILENT);
        }
    }

    private static boolean preReleaseSilentMode(Path file) {
        try (Reader reader = Files.newBufferedReader(file)) {
            JsonElement silentMode = JsonParser.parseReader(reader).getAsJsonObject().get("silentMode");
            return silentMode != null && silentMode.getAsBoolean();
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    public static void setMenuTheme(UiThemeMode theme) {
        menuTheme = theme;
        MidnightConfig.write(EnhancedSoundControl.MOD_ID);
    }

    public static SoundMode activeMode() {
        return soundMode;
    }

    public static void setActiveMode(SoundMode mode) {
        soundMode = mode;
        MidnightConfig.write(EnhancedSoundControl.MOD_ID);
    }
}
