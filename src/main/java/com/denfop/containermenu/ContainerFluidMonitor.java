package com.denfop.containermenu;

import com.denfop.api.transfer.FluidContainerAccess;
import com.denfop.blockentity.storage.BlockEntityFluidMonitor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

public class ContainerFluidMonitor extends ContainerMenuFullInv<BlockEntityFluidMonitor> {
    public boolean canShift = true;
    public boolean isActiveAllInventory = true;

    public ContainerFluidMonitor(BlockEntityFluidMonitor tileEntity1, Player entityPlayer) {
        super(entityPlayer, tileEntity1, 214, 218, false);
        this.addPlayerInventorySlots(player.getInventory(), 214, 218);
    }

    protected void addPlayerInventorySlots(net.minecraft.world.entity.player.Inventory inventory, int width, int height) {
        int n4 = (width - 162) / 2;

        int n3;
        for (n3 = 0; n3 < 3; ++n3) {
            for (int i = 0; i < 9; ++i) {
                this.addSlot(new Slot(inventory, i + n3 * 9 + 9, n4 + i * 18, height + -80 + n3 * 18) {
                    @Override
                    public boolean isActive() {
                        return base.sizeMode == 0 && isActiveAllInventory;
                    }
                });
            }
        }

        for (n3 = 0; n3 < 9; ++n3) {
            this.addSlot(new Slot(inventory, n3, n4 + n3 * 18, height + -24) {
                @Override
                public boolean isActive() {
                    return base.sizeMode == 0 && isActiveAllInventory;
                }
            });
        }


        for (n3 = 0; n3 < 3; ++n3) {
            for (int i = 0; i < 9; ++i) {
                this.addSlot(new Slot(inventory, i + n3 * 9 + 9, n4 + i * 18, height + 38 + -82 + n3 * 18) {
                    @Override
                    public boolean isActive() {
                        return base.sizeMode == 1 && isActiveAllInventory;
                    }
                });
            }
        }

        for (n3 = 0; n3 < 9; ++n3) {
            this.addSlot(new Slot(inventory, n3, n4 + n3 * 18, height + 36 + -24) {
                @Override
                public boolean isActive() {
                    return base.sizeMode == 1 && isActiveAllInventory;
                }
            });
        }

        for (n3 = 0; n3 < 3; ++n3) {
            for (int i = 0; i < 9; ++i) {
                this.addSlot(new Slot(inventory, i + n3 * 9 + 9, n4 + i * 18, height - 52 + -82 + n3 * 18) {
                    @Override
                    public boolean isActive() {
                        return base.sizeMode == 2 && isActiveAllInventory;
                    }
                });
            }
        }

        for (n3 = 0; n3 < 9; ++n3) {
            this.addSlot(new Slot(inventory, n3, n4 + n3 * 18, height - 54 + -24) {
                @Override
                public boolean isActive() {
                    return base.sizeMode == 2 && isActiveAllInventory;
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

    @Override
    public ItemStack quickMoveStack(Player player, int sourceSlotIndex) {
        if (player.level().isClientSide() || !canShift || this.base.network == null
                || !this.base.network.hasFreeEnergy() || sourceSlotIndex < 0 || sourceSlotIndex >= this.slots.size()) {
            return ItemStack.EMPTY;
        }
        Slot source = this.getSlot(sourceSlotIndex);
        ItemStack original = source.getItem();
        if (original.isEmpty() || !source.isActive() || !source.mayPickup(player)) return ItemStack.EMPTY;

        FluidStack fluid = FluidContainerAccess.previewDrain(original, Integer.MAX_VALUE);
        if (fluid.isEmpty()) return ItemStack.EMPTY;
        int requested = (int) Math.min(Integer.MAX_VALUE, (long) fluid.getAmount() * original.getCount());
        ItemStack result = this.base.network.exchangeMonitorFluid(original, fluid.copyWithAmount(requested),
                true, stack -> stack.isEmpty() || source.mayPlace(stack) && stack.getCount() <= source.getMaxStackSize(stack));
        if (result == null) return ItemStack.EMPTY;

        ItemStack moved = original.copy();
        source.set(result);
        this.broadcastChanges();
        return moved;
    }
}
