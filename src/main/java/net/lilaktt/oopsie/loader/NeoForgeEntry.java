//#if NEOFORGE
package net.lilaktt.oopsie.loader;

import net.lilaktt.oopsie.Oopsie;
import net.lilaktt.oopsie.gui.SettingsScreen;
import net.minecraft.commands.Commands;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Oopsie.ID, dist = Dist.CLIENT)
public final class NeoForgeEntry {
    public NeoForgeEntry(IEventBus bus, ModContainer container) {
        bus.addListener(RegisterKeyMappingsEvent.class, event -> event.register(Oopsie.TOGGLE));
        NeoForge.EVENT_BUS.addListener(RegisterClientCommandsEvent.class, event ->
                event.getDispatcher().register(Commands.literal(Oopsie.ID).executes(c -> Oopsie.openSettings())));
        IConfigScreenFactory settings = (owner, parent) -> new SettingsScreen(parent);
        container.registerExtensionPoint(IConfigScreenFactory.class, settings);
    }
}
//#endif
