//#if FORGE
package net.lilaktt.oopsie.loader;

import net.lilaktt.oopsie.Mc;
import net.lilaktt.oopsie.Oopsie;
import net.lilaktt.oopsie.gui.PromptView;
import net.lilaktt.oopsie.gui.SettingsScreen;
import net.minecraft.commands.Commands;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

final class ForgeClient {
    private ForgeClient() {
    }

    static void install() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(ForgeClient::keys);
        MinecraftForge.EVENT_BUS.addListener(ForgeClient::commands);
        MinecraftForge.EVENT_BUS.addListener(ForgeClient::hud);
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new SettingsScreen(parent)));
    }

    private static void keys(RegisterKeyMappingsEvent event) {
        event.register(Oopsie.TOGGLE);
    }

    private static void commands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(Oopsie.ID).executes(c -> Oopsie.openSettings()));
    }

    private static void hud(RenderGuiEvent.Post event) {
        PromptView.drawHud(event.getGuiGraphics());
    }
}
//#endif
