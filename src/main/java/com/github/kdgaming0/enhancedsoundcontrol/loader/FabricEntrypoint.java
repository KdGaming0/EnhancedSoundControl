package com.github.kdgaming0.enhancedsoundcontrol.loader;

//? if fabric {
import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.finder.FinderHud;
import com.github.kdgaming0.enhancedsoundcontrol.menu.SoundControlCommand;
import com.github.kdgaming0.enhancedsoundcontrol.menu.SoundMenu;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;

// Fabric entry point: subscribes to Fabric API's events and calls EnhancedSoundControl's handlers.
public final class FabricEntrypoint implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        EnhancedSoundControl.init();
        ClientTickEvents.START_CLIENT_TICK.register(EnhancedSoundControl::onStartTick);
        ClientTickEvents.END_CLIENT_TICK.register(EnhancedSoundControl::onEndTick);
        ClientLifecycleEvents.CLIENT_STARTED.register(EnhancedSoundControl::onClientStarted);
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> EnhancedSoundControl.onClientStopping());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> EnhancedSoundControl.onDisconnect());
        ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, level) -> EnhancedSoundControl.onLevelChange());

        KeyMapping.Category.register(SoundMenu.CATEGORY.id());
        KeyMappingHelper.registerKeyMapping(SoundMenu.openKey());
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) ->
                dispatcher.register(SoundControlCommand.<FabricClientCommandSource>create()));
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, FinderHud.ID,
                new FinderHud(EnhancedSoundControl.SOUND_FINDER));
    }
}
//?}
