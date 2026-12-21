package net.lilaktt.oopsie;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.lilaktt.oopsie.gui.PromptView;
import net.lilaktt.oopsie.gui.SettingsScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Oopsie implements ClientModInitializer {
    public static final String ID = "oopsie";
    public static final Logger LOG = LoggerFactory.getLogger(ID);
    private static boolean openSettings;

    @Override
    public void onInitializeClient() {
        KeyMapping toggle = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.oopsie.toggle", InputConstants.UNKNOWN.getValue(), KeyMapping.Category.MISC));

        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, Identifier.fromNamespaceAndPath(ID, "prompt"), (g, delta) -> {
            if (!(Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?>)) {
                PromptView.draw(g, g.guiWidth() / 2, g.guiHeight() / 2 + 14);
            }
        });
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof AbstractContainerScreen<?>) {
                ScreenEvents.afterExtract(screen).register((s, g, mouseX, mouseY, partial) -> {
                    g.nextStratum();
                    PromptView.draw(g, g.guiWidth() / 2, 6);
                });
            }
        });

        ClientTickEvents.START_CLIENT_TICK.register(client -> Gate.tick());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggle.consumeClick()) {
                Config config = Config.get();
                config.enabled = !config.enabled;
                config.save();
                Gate.clear();
                client.gui.hud.setOverlayMessage(Component.translatable(config.enabled ? "oopsie.toggle.on" : "oopsie.toggle.off"), false);
            }
            if (openSettings && client.gui.screen() == null) {
                openSettings = false;
                client.gui.setScreen(new SettingsScreen(null));
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            Gate.clear();
            Config.get().save();
        }));
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Config.get().save());

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(
                ClientCommands.literal("oopsie").executes(c -> {
                    openSettings = true;
                    return 1;
                })));
    }
}
