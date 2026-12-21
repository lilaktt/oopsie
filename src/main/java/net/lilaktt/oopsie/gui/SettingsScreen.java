package net.lilaktt.oopsie.gui;

import net.lilaktt.oopsie.Config;
import net.lilaktt.oopsie.Guard;
import net.lilaktt.oopsie.Mc;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class SettingsScreen extends Screen {
    private static final int TOP = 42;
    private static final int STEP = 22;
    private final Screen parent;

    public SettingsScreen(Screen parent) {
        super(Component.translatable("oopsie.settings.title"));
        this.parent = parent;
    }

    private int column() {
        return Math.min(180, (width - 24) / 2);
    }

    private int cellX(int index) {
        return index % 2 == 0 ? width / 2 - column() - 4 : width / 2 + 4;
    }

    private int cellY(int index) {
        return TOP + index / 2 * STEP;
    }

    @Override
    protected void init() {
        Config config = Config.get();
        for (Guard guard : Guard.values()) {
            int i = guard.ordinal();
            addRenderableWidget(CycleButton.onOffBuilder(config.set(guard))
                    .withTooltip(v -> Tooltip.create(guard.tip()))
                    .create(cellX(i) + 20, cellY(i), column() - 20, 20, guard.label(), (button, v) -> config.set(guard, v)));
        }
        int third = (column() * 2 + 8 - 8) / 3;
        int x = width / 2 - column() - 4;
        addRenderableWidget(CycleButton.onOffBuilder(config.enabled)
                .withTooltip(v -> Tooltip.create(Component.translatable("oopsie.settings.enabled.tip")))
                .create(x, height - 26, third, 20, Component.translatable("oopsie.settings.enabled"), (button, v) -> config.enabled = v));
        addRenderableWidget(CycleButton.onOffBuilder(config.sound)
                .create(x + third + 4, height - 26, third, 20, Component.translatable("oopsie.settings.sound"), (button, v) -> config.sound = v));
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(x + third * 2 + 8, height - 26, third, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial) {
        //#if MC < 1.20.2
        renderBackground(g);
        //#endif
        super.extractRenderState(g, mouseX, mouseY, partial);
        int x = width / 2 - column() - 4;
        g.text(font, title, x, 10, 0xFFFFFFFF, true);
        g.text(font, Component.translatable("oopsie.settings.caught", Config.get().caught), x, 22, 0xFFD8D2C6, true);
        PromptView.tape(g, x, 34, x + column() * 2 + 8);
        for (Guard guard : Guard.values()) {
            g.item(guard.icon(), cellX(guard.ordinal()), cellY(guard.ordinal()) + 2);
        }
    }

    @Override
    public void onClose() {
        Mc.setScreen(parent);
    }

    @Override
    public void removed() {
        Config.get().save();
    }
}
