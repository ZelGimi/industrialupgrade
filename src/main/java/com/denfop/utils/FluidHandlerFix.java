package com.denfop.utils;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public class FluidHandlerFix {
    public static boolean hasFluidHandler(ItemStack stack) {
        return !stack.isEmpty() && ItemAccess.forStack(stack).oneByOne().getCapability(Capabilities.Fluid.ITEM) != null;
    }

    public static boolean drainFromHand(Player player, InteractionHand hand, Fluid fluid, int amount) {
        if (player.level().isClientSide() || amount <= 0 || player.getItemInHand(hand).isEmpty()) {
            return false;
        }
        int slot = hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : Inventory.SLOT_OFFHAND;
        var handler = ItemAccess.forPlayerSlot(player, slot).oneByOne().getCapability(Capabilities.Fluid.ITEM);
        if (handler == null || handler.size() == 0) {
            return false;
        }
        FluidResource resource = handler.getResource(0);
        if (resource.isEmpty() || resource.getFluid() != fluid) {
            return false;
        }

        try (Transaction transaction = Transaction.openRoot()) {
            if (handler.extract(0, resource, amount, transaction) != amount) {
                return false;
            }
            transaction.commit();
            return true;
        }
    }
}
