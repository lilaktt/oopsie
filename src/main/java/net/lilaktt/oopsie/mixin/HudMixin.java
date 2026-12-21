//#if !FORGE
package net.lilaktt.oopsie.mixin;

import net.lilaktt.oopsie.gui.PromptView;
//#if MC >= 1.21 && MC < 26.4
import net.minecraft.client.DeltaTracker;
//#endif
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#if MC >= 26.2
import net.minecraft.client.gui.Hud;
//#else
import net.minecraft.client.gui.Gui;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//#if MC >= 26.2
@Mixin(Hud.class)
//#else
@Mixin(Gui.class)
//#endif
public abstract class HudMixin {
    //#if MC >= 26.4
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void oopsie$prompt(GuiGraphicsExtractor g, CallbackInfo ci) {
    //#elseif MC >= 26.1
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void oopsie$prompt(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
    //#elseif MC >= 1.21
    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V", at = @At("TAIL"))
    private void oopsie$prompt(GuiGraphicsExtractor g, DeltaTracker delta, CallbackInfo ci) {
    //#else
    @Inject(method = "render(Lnet/minecraft/client/gui/GuiGraphics;F)V", at = @At("TAIL"))
    private void oopsie$prompt(GuiGraphicsExtractor g, float delta, CallbackInfo ci) {
    //#endif
        PromptView.drawHud(g);
    }
}
//#endif
