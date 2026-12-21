package net.lilaktt.oopsie;

import com.mojang.blaze3d.platform.InputConstants;
import net.lilaktt.oopsie.gui.SettingsScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Oopsie {
    public static final String ID = "oopsie";
    public static final Logger LOG = LoggerFactory.getLogger(ID);
    //#if MC >= 1.21.9
    public static final KeyMapping TOGGLE = new KeyMapping("key.oopsie.toggle", InputConstants.UNKNOWN.getValue(), KeyMapping.Category.MISC);
    //#else
    public static final KeyMapping TOGGLE = new KeyMapping("key.oopsie.toggle", InputConstants.UNKNOWN.getValue(), "key.categories.misc");
    //#endif
    private static boolean openSettings;
    private static boolean inWorld;

    private Oopsie() {
    }

    public static int openSettings() {
        openSettings = true;
        return 1;
    }

    public static void tick(Minecraft mc) {
        Gate.tick();
        while (TOGGLE.consumeClick()) {
            Config config = Config.get();
            config.enabled = !config.enabled;
            config.save();
            Gate.clear();
            Mc.overlay(Component.translatable(config.enabled ? "oopsie.toggle.on" : "oopsie.toggle.off"));
        }
        if (openSettings && Mc.screen() == null) {
            openSettings = false;
            Mc.setScreen(new SettingsScreen(null));
        }
        if (inWorld && mc.level == null) {
            Gate.clear();
            Config.get().save();
        }
        inWorld = mc.level != null;
    }
}
