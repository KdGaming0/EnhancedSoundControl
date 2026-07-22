package com.github.kdgaming0.enhancedsoundcontrol.gui.components;

import com.daqem.uilib.gui.widget.ButtonWidget;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.NonNull;

/**
 * A button that skips the vanilla click sound so Test plays only the previewed sound.
 */
class SilentButton extends ButtonWidget {

    SilentButton(int x, int y, int width, int height, Component label, OnPress onPress) {
        super(x, y, width, height, label, onPress);
    }

    @Override
    public void playDownSound(@NonNull SoundManager soundManager) {
    }
}
