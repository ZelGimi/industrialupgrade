package com.denfop.mixin;

import com.denfop.api.item.energy.EnergyItem;
import com.denfop.datacomponent.DataComponentsInit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class MixinEnergyEquipmentSound {
    @Inject(method = "onEquipItem", at = @At("HEAD"), cancellable = true)
    private void industrialupgrade$ignoreChargeOnlyEquip(EquipmentSlot slot, ItemStack oldStack,
                                                         ItemStack newStack, CallbackInfo ci) {
        if (oldStack.isEmpty() || newStack.isEmpty() || oldStack.getItem() != newStack.getItem()
                || !(newStack.getItem() instanceof EnergyItem)) return;
        if (ItemStack.isSameItemSameComponents(oldStack, newStack)) return;
        ItemStack oldComparable = oldStack.copy();
        ItemStack newComparable = newStack.copy();
        oldComparable.remove(DataComponentsInit.ENERGY.get());
        newComparable.remove(DataComponentsInit.ENERGY.get());
        oldComparable.remove(DataComponentsInit.STORAGE.get());
        newComparable.remove(DataComponentsInit.STORAGE.get());
        if (ItemStack.isSameItemSameComponents(oldComparable, newComparable)) ci.cancel();
    }
}
