package com.github.kdgaming0.enhancedsoundcontrol;

//? if fabric {
import net.fabricmc.loader.api.FabricLoader;
//?} else {
/*import net.neoforged.fml.loading.FMLPaths;
*///?}

import java.nio.file.Path;

/**
 * What differs between Fabric and NeoForge outside their entry points ({@code loader} package).
 */
public final class Platform {

    /**
     * Whether SkyBlock island detection exists: it needs HM API, which is Fabric-only. Without it the player is
     * never on SkyBlock, so island values are kept in the file but never shown, edited or applied.
     */
    //? if fabric {
    public static final boolean SKYBLOCK = true;
    //?} else
    /*public static final boolean SKYBLOCK = false;*/

    private Platform() {
    }

    public static Path configDir() {
        //? if fabric {
        return FabricLoader.getInstance().getConfigDir();
        //?} else
        /*return FMLPaths.CONFIGDIR.get();*/
    }
}
