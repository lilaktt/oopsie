package net.lilaktt.oopsie.mixin;

import net.lilaktt.oopsie.Checks;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//#if MC >= 26.3
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//#endif
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public abstract class GameModeMixin {
    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void oopsie$useItemOn(LocalPlayer player, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        InteractionResult blocked = Checks.useOn(player, hand, hit);
        if (blocked != null) {
            cir.setReturnValue(blocked);
        }
    }

    @Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
    private void oopsie$useItem(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (!Checks.allowUse(player, hand)) {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }

    //#if MC >= 26.3
    @Inject(method = "dropItem", at = @At("HEAD"), cancellable = true)
    private void oopsie$dropItem(LocalPlayer player, boolean all, CallbackInfo ci) {
        if (!Checks.allowDrop(player, player.getMainHandItem())) {
            ci.cancel();
        }
    }
    //#endif
}
