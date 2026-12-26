package com.denfop.containermenu;

import com.denfop.IUItem;
import com.denfop.items.ItemStackUpgradeModules;
import com.denfop.items.UpgradeSlot;
import com.denfop.items.UpgradeSlot1;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class ContainerMenuUpgrade extends ContainerMenuBase<ItemStackUpgradeModules> {
    public ContainerMenuUpgrade(ItemStackUpgradeModules Toolbox1, Player player) {
        super(Toolbox1, player);
        if (IUItem.ejectorUpgrade.is(Toolbox1.itemStack1.getItem()) || IUItem.pullingUpgrade.is(Toolbox1.itemStack1.getItem())) {
            for (int i = 0; i < 9; i++) {
                this.addSlotToContainer(new SlotVirtual(Toolbox1, i, 33 - 27 + i * 18, 123, new UpgradeSlot1(Toolbox1)));
            }
        }
        if (IUItem.fluidEjectorUpgrade.is(Toolbox1.itemStack1.getItem()) || IUItem.fluidpullingUpgrade.is(Toolbox1.itemStack1
                .getItem())) {
            for (int i = 0; i < 9; i++) {
                this.addSlotToContainer(new SlotVirtual(Toolbox1, i, 33 - 27 + i * 18, 123, new UpgradeSlot(Toolbox1)));
            }
        }
        this.addPlayerInventorySlots(Toolbox1.player.getInventory(), 174, 230);
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        if (!base.stillValid(player))
            return;
        int bound = base.getBoundSlot();

        if (slot >= 0 && slot < this.slots.size()) {
            Slot target = this.slots.get(slot);
            if (target.container == player.getInventory() && target.getSlotIndex() == bound)
                return;
        }
        if (type == ClickType.SWAP && button == bound)
            return;

        if (type == ClickType.PICKUP_ALL && !getCarried().isEmpty()
                && ItemStack.isSameItemSameComponents(getCarried(), base.getLiveStack()))
            return;
        super.clicked(slot, button, type, player);
    }
}
