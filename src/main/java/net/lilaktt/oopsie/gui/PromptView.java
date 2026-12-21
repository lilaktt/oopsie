package net.lilaktt.oopsie.gui;

import net.lilaktt.oopsie.Gate;
import net.lilaktt.oopsie.Mc;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

public final class PromptView {
    private static final int YELLOW = 0xFFF2B61C;
    private static final int BLACK = 0xFF1E1B16;
    private static final int TAPE_H = 5;
    private static int drawn;

    private PromptView() {
    }

    public static int drawn() {
        return drawn;
    }

    public static void drawHud(GuiGraphicsExtractor g) {
        if (Mc.screen() instanceof AbstractContainerScreen<?>) {
            return;
        }
        //#if MC >= 1.21.6
        draw(g, g.guiWidth() / 2, g.guiHeight() / 2 + 14);
        //#else
        drawAt(g, g.guiHeight() / 2 + 14, 9000);
        //#endif
    }

    public static void drawInScreen(GuiGraphicsExtractor g) {
        if (Gate.prompt() == null) {
            return;
        }
        //#if MC >= 1.21.6
        g.nextStratum();
        draw(g, g.guiWidth() / 2, 6);
        //#else
        drawAt(g, 6, 400);
        //#endif
    }

    //#if MC < 1.21.6
    private static void drawAt(GuiGraphicsExtractor g, int y, int depth) {
        g.pose().pushPose();
        g.pose().translate(0, 0, depth);
        draw(g, g.guiWidth() / 2, y);
        g.pose().popPose();
    }
    //#endif

    private static void draw(GuiGraphicsExtractor g, int centerX, int y) {
        Gate.Prompt prompt = Gate.prompt();
        if (prompt == null) {
            return;
        }
        drawn++;
        Font font = Minecraft.getInstance().font;
        List<FormattedCharSequence> lines = font.split(prompt.message, Math.min(260, g.guiWidth() - 40));
        int w = 100;
        for (FormattedCharSequence line : lines) {
            w = Math.max(w, font.width(line));
        }
        long age = prompt.age();
        int shake = age < 160 ? (age / 40 % 2 == 0 ? 1 : -1) : 0;
        int x0 = centerX - w / 2 - 6 + shake, x1 = centerX + w / 2 + 6 + shake;
        int bottom = y + 5 + lines.size() * 10;
        g.fill(x0, y, x1, bottom, 0xB0100E0B);
        int textY = y + 4;
        for (FormattedCharSequence line : lines) {
            g.text(font, line, centerX - font.width(line) / 2 + shake, textY, 0xFFFFFFFF, true);
            textY += 10;
        }
        float left = Math.max(0f, Math.min(1f, 1 - age / (float) Gate.WINDOW_MS));
        tape(g, x0, bottom, x0 + Math.round((x1 - x0) * left));
        g.fill(x0 + Math.round((x1 - x0) * left), bottom, x1, bottom + TAPE_H, 0xB0100E0B);
    }

    public static void tape(GuiGraphicsExtractor g, int x0, int y, int x1) {
        if (x1 <= x0) {
            return;
        }
        g.fill(x0, y, x1, y + TAPE_H, YELLOW);
        for (int row = 0; row < TAPE_H; row++) {
            for (int x = x0 - 10 + (TAPE_H - 1 - row); x < x1; x += 10) {
                int from = Math.max(x, x0), to = Math.min(x + 5, x1);
                if (to > from) {
                    g.fill(from, y + row, to, y + row + 1, BLACK);
                }
            }
        }
    }
}
