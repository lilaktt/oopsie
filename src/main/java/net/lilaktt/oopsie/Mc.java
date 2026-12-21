package net.lilaktt.oopsie;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class Mc {
    private Mc() {
    }

    public static Screen screen() {
        //#if MC >= 26.2
        return Minecraft.getInstance().gui.screen();
        //#else
        return Minecraft.getInstance().screen;
        //#endif
    }

    public static void setScreen(Screen screen) {
        //#if MC >= 26.2
        Minecraft.getInstance().gui.setScreen(screen);
        //#else
        Minecraft.getInstance().setScreen(screen);
        //#endif
    }

    public static void overlay(Component text) {
        //#if MC >= 26.2
        Minecraft.getInstance().gui.hud.setOverlayMessage(text, false);
        //#else
        Minecraft.getInstance().gui.setOverlayMessage(text, false);
        //#endif
    }
}
