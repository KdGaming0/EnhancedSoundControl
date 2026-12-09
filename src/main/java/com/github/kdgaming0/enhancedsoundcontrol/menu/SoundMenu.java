package com.github.kdgaming0.enhancedsoundcontrol.menu;

import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.config.ModConfig;
import com.mojang.blaze3d.platform.InputConstants;
import eu.midnightdust.lib.config.MidnightConfig;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Ways into the sound menu: the open key (Left Alt + S by default; the modifier is a setting, so other
 * mods and vanilla can use the same key) and {@link SoundControlCommand}, which can also open the settings.
 *
 * <p>All of them only request a screen. A key press opens it at the start of the client tick, before the
 * player moves: opening a screen releases held keys, so a key shared with movement (S walks backwards)
 * doesn't move the player for a tick first. A command runs while chat is still open and chat closes itself
 * right after, so its request waits for the end of the tick.
 */
public final class SoundMenu {

    /**
     * The Controls category of the open key. Not registered here: Fabric uses {@code Category.register}, NeoForge
     * its key mapping event; records compare by id, so both match this one.
     */
    public static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath(EnhancedSoundControl.MOD_ID, "main"));

    private static @Nullable Supplier<Screen> requested;
    private static @Nullable KeyMapping openKey;

    private SoundMenu() {
    }

    /**
     * The open key, made once; the loader entry point registers it (and its category) with the game.
     */
    public static KeyMapping openKey() {
        if (openKey == null) {
            openKey = new KeyMapping("key." + EnhancedSoundControl.MOD_ID + ".open_menu",
                    //? if >=26.3 {
                    InputConstants.Type.KEYBOARD, InputConstants.KEY_S, CATEGORY);
                    //?} else
                    /*InputConstants.Type.KEYSYM, InputConstants.KEY_S, CATEGORY);*/
        }
        return openKey;
    }

    public static void onStartTick(Minecraft client) {
        if (openKey != null) {
            while (openKey.consumeClick()) {
                if (ModConfig.modifierKey.isHeld()) {
                    requestOpen();
                }
            }
        }
        openIfRequested(client);
    }

    public static void onEndTick(Minecraft client) {
        openIfRequested(client);
    }

    private static void openIfRequested(Minecraft client) {
        if (requested != null) {
            Screen screen = requested.get();
            requested = null;
            client.gui.setScreen(screen);
        }
    }

    /**
     * True when {@code event} is the menu key pressed with its modifier, as it would open the menu.
     */
    public static boolean isMenuKey(KeyEvent event) {
        return openKey != null && openKey.matches(event) && ModConfig.modifierKey.isHeld();
    }

    /**
     * The menu's key as the player presses it, e.g. "Left Alt + S", following Controls and the modifier setting.
     */
    public static Component shortcut() {
        Component key = openKey != null ? openKey.getTranslatedKeyMessage() : Component.literal("S");
        if (ModConfig.modifierKey == ModConfig.ModifierKey.NONE) {
            return key;
        }
        return Component.translatable("enhancedsoundcontrol.shortcut",
                Component.translatable("enhancedsoundcontrol.midnightconfig.enum.ModifierKey." + ModConfig.modifierKey.name()),
                key);
    }

    public static void requestOpen() {
        requested = SoundMenuScreen::new;
    }

    /**
     * The mod's settings, with no parent: closing them returns to the game.
     */
    public static void requestOpenSettings() {
        requested = () -> MidnightConfig.getScreen(null, EnhancedSoundControl.MOD_ID);
    }
}
