package com.github.kdgaming0.enhancedsoundcontrol.loader;

//? if neoforge {
/*import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedsoundcontrol.finder.FinderHud;
import com.github.kdgaming0.enhancedsoundcontrol.menu.SoundControlCommand;
import com.github.kdgaming0.enhancedsoundcontrol.menu.SoundMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.GameShuttingDownEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

// NeoForge entry point: subscribes to NeoForge's events and calls EnhancedSoundControl's handlers.
// No SkyBlock: HM API is Fabric-only (Platform.SKYBLOCK).
@Mod(value = EnhancedSoundControl.MOD_ID, dist = Dist.CLIENT)
public final class NeoForgeEntrypoint {

    public NeoForgeEntrypoint(IEventBus modBus) {
        EnhancedSoundControl.init();

        modBus.addListener(RegisterKeyMappingsEvent.class, event -> {
            event.registerCategory(SoundMenu.CATEGORY);
            event.register(SoundMenu.openKey());
        });
        modBus.addListener(RegisterGuiLayersEvent.class, event -> event.registerBelow(VanillaGuiLayers.CHAT,
                FinderHud.ID, new FinderHud(EnhancedSoundControl.SOUND_FINDER)));

        IEventBus game = NeoForge.EVENT_BUS;
        game.addListener(ClientTickEvent.Pre.class, event -> {
            Minecraft client = Minecraft.getInstance();
            // NeoForge has no "client started" event; the sound manager exists by the first tick.
            EnhancedSoundControl.onClientStarted(client);
            EnhancedSoundControl.onStartTick(client);
        });
        game.addListener(ClientTickEvent.Post.class, event -> EnhancedSoundControl.onEndTick(Minecraft.getInstance()));
        game.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> EnhancedSoundControl.onDisconnect());
        game.addListener(LevelEvent.Load.class, event -> {
            if (event.getLevel().isClientSide()) {
                EnhancedSoundControl.onLevelChange();
            }
        });
        game.addListener(GameShuttingDownEvent.class, event -> EnhancedSoundControl.onClientStopping());
        game.addListener(RegisterClientCommandsEvent.class, event ->
                event.getDispatcher().register(SoundControlCommand.<CommandSourceStack>create()));
    }
}
*///?}
