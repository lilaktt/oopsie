package net.lilaktt.oopsie.mixin;

import net.lilaktt.oopsie.Checks;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void oopsie$startAttack(CallbackInfoReturnable<Boolean> cir) {
        if (!Checks.allowAttack((Minecraft) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    @ModifyVariable(method = "continueAttack", at = @At("HEAD"), argsOnly = true)
    private boolean oopsie$continueAttack(boolean down) {
        return down && Checks.allowMining((Minecraft) (Object) this);
    }
}
