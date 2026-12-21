package net.lilaktt.oopsie.mixin;

import net.lilaktt.oopsie.Checks;
import net.minecraft.client.Minecraft;
//#if MC >= 26.4
import net.minecraft.client.gui.components.inventory.SlotWidget;
//#endif
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class ContainerScreenMixin {
    //#if MC >= 26.4
    @Inject(method = "slotClicked(Lnet/minecraft/client/gui/components/inventory/SlotWidget;IILnet/minecraft/world/inventory/ContainerInput;)V",
            at = @At("HEAD"), cancellable = true)
    private void oopsie$slotClicked(SlotWidget widget, int slotId, int button, ContainerInput input, CallbackInfo ci) {
        Slot slot = widget == null ? null : widget.slot();
    //#else
    @Inject(method = "slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ContainerInput;)V",
            at = @At("HEAD"), cancellable = true)
    private void oopsie$slotClicked(Slot slot, int slotId, int button, ContainerInput input, CallbackInfo ci) {
    //#endif
        Minecraft mc = Minecraft.getInstance();
        if (input == ContainerInput.THROW && slot != null && slot.hasItem() && mc.player != null
                && !Checks.allowDrop(mc.player, slot.getItem())) {
            ci.cancel();
        }
    }
}
