package net.lilaktt.oopsie;

import java.nio.file.Path;
//#if FABRIC
import net.fabricmc.loader.api.FabricLoader;
//#elseif NEOFORGE
import net.neoforged.fml.loading.FMLPaths;
//#else
import net.minecraftforge.fml.loading.FMLPaths;
//#endif

final class Platform {
    private Platform() {
    }

    static Path configDir() {
        //#if FABRIC
        return FabricLoader.getInstance().getConfigDir();
        //#else
        return FMLPaths.CONFIGDIR.get();
        //#endif
    }
}
