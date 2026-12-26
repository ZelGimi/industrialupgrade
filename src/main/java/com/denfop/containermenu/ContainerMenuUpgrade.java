package com.denfop.containermenu;


import com.denfop.IUItem;
import com.denfop.items.ItemStackUpgradeModules;
import com.denfop.items.UpgradeSlot;
import com.denfop.items.UpgradeSlot1;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class ContainerMenuUpgrade extends ContainerMenuBase<ItemStackUpgradeModules> {


    public ContainerMenuUpgrade(ItemStackUpgradeModules Toolbox1, Player player) {
        super(Toolbox1, player);
        if (IUItem.ejectorUpgrade.is(Toolbox1.itemStack1.getItem()) || IUItem.pullingUpgrade.is(Toolbox1.itemStack1.getItem())) {
            for (int i = 0; i < 9; i++) {
                this.addSlotToContainer(new SlotVirtual(Toolbox1, i, 33 - 27 + i * 18, 123, new UpgradeSlot1(Toolbox1)));
            }
        }
        if (IUItem.fluidEjectorUpgrade.is(Toolbox1.itemStack1.getItem()) || IUItem.fluidpullingUpgrade.is(Toolbox1.itemStack1.getItem())) {
            for (int i = 0; i < 9; i++) {
                this.addSlotToContainer(new SlotVirtual(Toolbox1, i, 33 - 27 + i * 18, 123, new UpgradeSlot(Toolbox1)));
            }
        }
        this.addPlayerInventorySlots(Toolbox1.player.getInventory(), 174, 230);


    }
    @Override
    public void clicked(int slot, int button, ContainerInput type, Player player) {
        if (!base.stillValid(player)) return;
        if (slot >= 0 && slot < this.slots.size() && isBoundSlot(this.slots.get(slot))) return;
        if (type == ContainerInput.SWAP && button == base.getBoundSlot()) return;
        super.clicked(slot, button, type, player);
    }

    private boolean isBoundSlot(Slot slot) {
        return slot.container == this.getInventory() && slot.getSlotIndex() == base.getBoundSlot();
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack carried, Slot target) {
        return !isBoundSlot(target) && super.canTakeItemForPickAll(carried, target);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        if (!base.stillValid(player) || slotIndex < 0 || slotIndex >= this.slots.size()) return ItemStack.EMPTY;

        Slot source = this.slots.get(slotIndex);
        if (source.container != player.getInventory() || isBoundSlot(source)
                || !source.hasItem() || !source.mayPickup(player)) {
            return ItemStack.EMPTY;
        }

        int hotbarSize = net.minecraft.world.entity.player.Inventory.getSelectionSize();
        boolean sourceIsHotbar = source.getSlotIndex() < hotbarSize;
        List<Slot> targets = this.slots.stream()
                .filter(slot -> slot.container == player.getInventory() && !isBoundSlot(slot))
                .filter(slot -> (slot.getSlotIndex() < hotbarSize) != sourceIsHotbar)
                .toList();
        ItemStack original = source.getItem();
        ItemStack remainder = original.copy();
        if (!moveItemStackTo(remainder, targets, 0, targets.size(), false)) return ItemStack.EMPTY;
        source.set(remainder.isEmpty() ? ItemStack.EMPTY : remainder);
        source.onTake(player, original);
        return original;
    }
}
