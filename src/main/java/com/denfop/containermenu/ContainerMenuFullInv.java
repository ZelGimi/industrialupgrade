package com.denfop.containermenu;

import com.denfop.api.storage.StorageNetwork;
import com.denfop.blockentity.base.BlockEntityInventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.PlayerInventoryWrapper;

public abstract class ContainerMenuFullInv<T extends BlockEntityInventory> extends ContainerMenuBase<T> {
    public ContainerMenuFullInv(Player player, T t, int height) {
        super(t, player);
        if (player != null)
            this.addPlayerInventorySlots(player.getInventory(), height);
    }

    public ContainerMenuFullInv(Player player, T base) {
        super(base, player);
        this.addPlayerInventorySlots(player.getInventory(), 166);
    }

    public ContainerMenuFullInv(T base, Player player) {
        super(base, player);
        this.addPlayerInventorySlots(player.getInventory(), 166);
    }

    public ContainerMenuFullInv(Player player, T t, int width, int height, boolean addSlots) {
        super(t, player);
        if (addSlots)
            this.addPlayerInventorySlots(player.getInventory(), width, height);
    }

    public ContainerMenuFullInv(Player player, T t, int width, int height) {
        this(player, t, width, height, true);
    }

    protected ItemStack shiftDepositToStorage(Player player, int slotIndex, StorageNetwork network) {
        if (player.level().isClientSide() || network == null || !network.hasFreeEnergy()
                || slotIndex < 0 || slotIndex >= this.slots.size()) return ItemStack.EMPTY;
        Slot slot = this.getSlot(slotIndex);
        ItemStack original = slot.getItem().copy();
        if (slot.container != player.getInventory() || !slot.isActive()
                || !slot.mayPickup(player) || original.isEmpty()) return ItemStack.EMPTY;

        var inventory = PlayerInventoryWrapper.of(player).getMainSlots();
        int moved = network.depositMonitorItems(original, inventory, slot.getContainerSlot());
        if (moved == 0) return ItemStack.EMPTY;

        slot.onTake(player, original.copyWithCount(moved));
        this.broadcastChanges();
        return original;
    }
}
