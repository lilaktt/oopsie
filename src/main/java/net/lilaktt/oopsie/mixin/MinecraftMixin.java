package net.lilaktt.oopsie.mixin;

import net.lilaktt.oopsie.Checks;
import net.lilaktt.oopsie.Config;
import net.lilaktt.oopsie.Oopsie;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void oopsie$tick(CallbackInfo ci) {
        Oopsie.tick((Minecraft) (Object) this);
    }

    @Inject(method = "stop", at = @At("HEAD"))
    private void oopsie$stop(CallbackInfo ci) {
        Config.get().save();
    }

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
