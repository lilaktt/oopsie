//#if FABRIC
package net.lilaktt.oopsie.loader;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.lilaktt.oopsie.Oopsie;

public final class FabricEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMappingHelper.registerKeyMapping(Oopsie.TOGGLE);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) ->
                dispatcher.register(ClientCommands.literal(Oopsie.ID).executes(c -> Oopsie.openSettings())));
    }
}
//#endif
