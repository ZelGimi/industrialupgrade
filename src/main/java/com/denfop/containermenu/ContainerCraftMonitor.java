package com.denfop.containermenu;

import com.denfop.api.storage.autocrafting.SameStack;
import com.denfop.blockentity.storage.BlockEntityCraftMonitor;
import com.denfop.blockentity.storage.BlockEntityPatternMonitor;
import com.denfop.utils.ModUtils;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class ContainerCraftMonitor extends ContainerMenuFullInv<BlockEntityCraftMonitor> {
    public boolean canShift = true;
    public boolean isActiveAllInventory = true;

    public ContainerCraftMonitor(BlockEntityCraftMonitor tileEntity1, Player entityPlayer) {
        super(entityPlayer, tileEntity1, 214, 218, false);
        this.addPlayerInventorySlots(player.getInventory(), 214, 219 + 36);
        for (int i = 0; i < 9; i++) {
            int index = i % 9;

            int x = 44 + (index % 3) * 18;
            int y = 114 + (index / 3) * 18;

            addSlotToContainer(new SlotVirtualMonitor(tileEntity1, i, x, y, tileEntity1.inputItems)

                    {
                @Override
                public boolean isActive() {
                    return isActiveAllInventory;
                }
            });
        }
        for (int i = 4; i < 5; i++) {
            int index = i % 9;

            int x = 116 + (index % 3) * 18;
            int y = 114 + (index / 3) * 18;

            addSlotToContainer(new SlotVirtualMonitor(tileEntity1, 0, x, y, tileEntity1.outputItems)

                    {
                @Override
                public boolean isActive() {
                    return isActiveAllInventory;
                }

                @Override
                public void slotClick(int slotId, int dragType, ClickType clickType, Player player) {
                    if (!player.containerMenu.getCarried().isEmpty()
                            || tileEntity1.outputItems.getItem(0).isEmpty()) {
                        super.slotClick(slotId, dragType, clickType, player);
                        return;
                    }

                    if (clickType != ClickType.PICKUP
                            && clickType != ClickType.QUICK_MOVE) {
                        return;
                    }

                    List<SameStack> recipe = new java.util.ArrayList<>();

                    for (int inputIndex = 0;
                            inputIndex < tileEntity1.inputItems.getContainerSize();
                            inputIndex++) {
                        ItemStack input = tileEntity1.inputItems.getItem(inputIndex);

                        if (input.isEmpty()) {
                            continue;
                        }

                        SameStack current = new SameStack(input.copy());

                        boolean merged = false;

                        for (SameStack existing : recipe) {
                            if (existing.equals(current)) {
                                existing.addCount(current.getAmount(), true);
                                merged = true;
                                break;
                            }
                        }

                        if (!merged) {
                            recipe.add(current);
                        }
                    }

                    if (recipe.isEmpty()) {
                        return;
                    }

                    int maxCrafts = Integer.MAX_VALUE;

                    for (SameStack required : recipe) {
                        if (!required.isItem()) {
                            maxCrafts = 0;
                            break;
                        }

                        ItemStack check = required.getStack().copy();
                        check.setCount(Integer.MAX_VALUE);

                        int available =
                                tileEntity1.network.canRemoveMonitor(check);

                        if (available <= 0) {
                            maxCrafts = 0;
                            break;
                        }

                        int requiredPerCraft =
                                Math.max(required.getAmount(), 1);

                        int possible =
                                available / requiredPerCraft;

                        maxCrafts = Math.min(maxCrafts, possible);

                        if (maxCrafts <= 0) {
                            break;
                        }
                    }

                    if (maxCrafts <= 0 || maxCrafts == Integer.MAX_VALUE) {
                        return;
                    }

                    ItemStack output =
                            tileEntity1.outputItems.getItem(0).copy();

                    if (output.isEmpty()) {
                        return;
                    }

                    int outputPerCraft =
                            Math.max(output.getCount(), 1);

                    boolean shift =
                            clickType == ClickType.QUICK_MOVE;

                    int craftCount;

                    if (!shift) {
                        craftCount = 1;
                    } else if (dragType == 0) {
                        int maxStackCrafts =
                                output.getMaxStackSize() / outputPerCraft;

                        if (maxStackCrafts <= 0) {
                            return;
                        }

                        craftCount = Math.min(
                                maxCrafts,
                                maxStackCrafts
                        );
                    } else {
                        int inventoryCapacity = 0;

                        for (int inventorySlot = 0;
                                inventorySlot < 36;
                                inventorySlot++) {
                            ItemStack inventoryStack =
                                    player.getInventory().getItem(inventorySlot);

                            if (inventoryStack.isEmpty()) {
                                inventoryCapacity +=
                                        output.getMaxStackSize();
                            } else if (ItemStack.isSameItemSameComponents(
                                    inventoryStack,
                                    output)) {
                                inventoryCapacity += Math.max(
                                        inventoryStack.getMaxStackSize()
                                        - inventoryStack.getCount(),
                                        0
                                );
                            }
                        }

                        int inventoryCrafts =
                                inventoryCapacity / outputPerCraft;

                        craftCount = Math.min(
                                maxCrafts,
                                inventoryCrafts
                        );
                    }

                    if (craftCount <= 0) {
                        return;
                    }

                    int outputAmount =
                            outputPerCraft * craftCount;

                    output.setCount(outputAmount);

                    if (player.level().isClientSide) {
                        return;
                    }

                    if (shift && dragType == 1) {
                        int inventoryCapacity = 0;

                        for (int inventorySlot = 0;
                                inventorySlot < 36;
                                inventorySlot++) {
                            ItemStack inventoryStack =
                                    player.getInventory().getItem(inventorySlot);

                            if (inventoryStack.isEmpty()) {
                                inventoryCapacity +=
                                        output.getMaxStackSize();
                            } else if (ItemStack.isSameItemSameComponents(
                                    inventoryStack,
                                    output)) {
                                inventoryCapacity += Math.max(
                                        inventoryStack.getMaxStackSize()
                                        - inventoryStack.getCount(),
                                        0
                                );
                            }
                        }

                        int inventoryCrafts =
                                inventoryCapacity / outputPerCraft;

                        if (inventoryCrafts <= 0) {
                            return;
                        }

                        craftCount = Math.min(
                                craftCount,
                                inventoryCrafts
                        );

                        if (craftCount <= 0) {
                            return;
                        }

                        outputAmount =
                                outputPerCraft * craftCount;

                        output.setCount(outputAmount);
                    }

                    for (SameStack required : recipe) {
                        int requiredAmount =
                                required.getAmount() * craftCount;

                        ItemStack check =
                                required.getStack().copy();

                        check.setCount(requiredAmount);

                        int available =
                                tileEntity1.network.canRemoveMonitor(check);

                        if (available < requiredAmount) {
                            return;
                        }
                    }

                    for (SameStack required : recipe) {
                        int removeAmount =
                                required.getAmount() * craftCount;

                        ItemStack remove =
                                required.getStack().copy();

                        remove.setCount(removeAmount);

                        int available =
                                tileEntity1.network.canRemoveMonitor(remove);

                        if (available < removeAmount) {
                            return;
                        }

                        tileEntity1.network.removeStack(
                                remove
                        );
                    }

                    if (!shift) {
                        player.containerMenu.setCarried(output);
                    } else {
                        ItemStack remaining = output.copy();

                        while (!remaining.isEmpty()) {
                            int amount = Math.min(
                                    remaining.getCount(),
                                    remaining.getMaxStackSize()
                            );

                            ItemStack stackToAdd = remaining.copy();
                            stackToAdd.setCount(amount);

                            ContainerCraftMonitor.this.moveItemStackTo(
                                    stackToAdd,
                                    0,
                                    36,
                                    false
                            );

                            if (!stackToAdd.isEmpty()) {
                                break;
                            }

                            remaining.shrink(amount);
                        }
                        if (!remaining.isEmpty()) {
                            return;
                        }
                    }

                    player.containerMenu.broadcastChanges();
                }
            });
        }
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (this.base.network != null)
            this.base.network.canUpdate = true;
        this.base.checkField = false;
    }

    protected void addPlayerInventorySlots(net.minecraft.world.entity.player.Inventory inventory, int width,
            int height) {
        int n4 = (width - 162) / 2;

        int n3;
        for (n3 = 0; n3 < 3; ++n3) {
            for (int i = 0; i < 9; ++i) {
                this.addSlot(new Slot(inventory, i + n3 * 9 + 9, n4 + i * 18, height + -80 + n3 * 18)

                        {
                    @Override
                    public boolean isActive() {
                        return isActiveAllInventory;
                    }
                });
            }
        }

        for (n3 = 0; n3 < 9; ++n3) {
            this.addSlot(new Slot(inventory, n3, n4 + n3 * 18, height + -24)

                    {
                @Override
                public boolean isActive() {
                    return isActiveAllInventory;
                }
            });
        }
    }

    public ItemStack quickMoveStack(Player player, int sourceSlotIndex) {
        Slot sourceSlot = this.getSlot(sourceSlotIndex);
        if (sourceSlot != null && sourceSlot.hasItem() && canShift && this.base.network != null && this.base.network.hasFreeEnergy()) {
            ItemStack insert = sourceSlot.getItem().copy();
            int canAdd = this.base.network.canAdd(insert);
            if (canAdd > 0) {
                insert.setCount(canAdd);
                this.base.network.addStack(insert.getItem(), insert.getComponents(), insert.getCount());
                sourceSlot.set(insert.split(sourceSlot.getItem().getCount() - insert.getCount()));
                sourceSlot.onTake(player, sourceSlot.getItem());
                if (!player.level().isClientSide) {
                    this.broadcastChanges();
                }
            }
        }

        return ModUtils.emptyStack;
    }
}
