//#if FORGE
package net.lilaktt.oopsie.loader;

import net.lilaktt.oopsie.Oopsie;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(Oopsie.ID)
public final class ForgeEntry {
    public ForgeEntry() {
        if (FMLEnvironment.dist.isClient()) {
            ForgeClient.install();
        }
    }
}
//#endif
