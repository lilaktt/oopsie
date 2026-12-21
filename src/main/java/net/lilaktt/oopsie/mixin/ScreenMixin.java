package net.lilaktt.oopsie.mixin;

import net.lilaktt.oopsie.gui.PromptView;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin {
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"))
    //#if MC >= 26.4
    private void oopsie$prompt(GuiGraphicsExtractor g, CallbackInfo ci) {
    //#else
    private void oopsie$prompt(GuiGraphicsExtractor g, int mouseX, int mouseY, float partial, CallbackInfo ci) {
    //#endif
        if ((Object) this instanceof AbstractContainerScreen<?>) {
            PromptView.drawInScreen(g);
        }
    }
}
