package com.denfop.items;

import com.denfop.IUItem;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.ContainerMenuUpgrade;
import com.denfop.datacomponent.ContainerAdditionalItem;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.screen.ScreenIndustrialUpgrade;
import com.denfop.screen.ScreenUpgrade;
import com.denfop.utils.FluidHandlerFix;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ItemStackUpgradeModules extends ItemStackInventory {
    private static final int FILTER_COUNT = 9;
    public final ItemStack itemStack1;
    public final List<ItemStack> list;
    public ContainerAdditionalItem containerAdditionItem;
    public List<FluidStack> fluidStackList;
    private final int boundSlot;
    private final boolean fluid;
    private final Item expectedItem;

    public ItemStackUpgradeModules(Player player, ItemStack stack) {
        super(player, stack, FILTER_COUNT, false);
        this.itemStack1 = stack;
        this.expectedItem = stack.getItem();
        this.boundSlot = findSlot(player, stack);
        this.fluid = !(stack.is(IUItem.ejectorUpgrade.getItem()) || stack.is(IUItem.pullingUpgrade.getItem()));
        this.containerAdditionItem = stack.getOrDefault(DataComponentsInit.CONTAINER_ADDITIONAL, ContainerAdditionalItem
                .EMPTY);
        this.list = this.inventory;
        this.fluidStackList = new ArrayList<>(Collections.nCopies(FILTER_COUNT, FluidStack.EMPTY));
        List<ItemStack> saved = containerAdditionItem.listItem();
        for (int i = 0; i < Math.min(FILTER_COUNT, saved.size()); i++) {
            ItemStack filter = saved.get(i);
            if (filter != null && !filter.isEmpty()) {
                this.list.set(i, filter.copyWithCount(1));
                if (fluid)
                    this.fluidStackList.set(i, readFluidFilter(filter));
            }
        }
    }

    private static int findSlot(Player player, ItemStack stack) {
        if (player == null || stack.isEmpty())
            return -1;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i) == stack)
                return i;
        }
        return -1;
    }

    public int getBoundSlot() {
        return boundSlot;
    }

    public ItemStack getLiveStack() {
        if (boundSlot < 0 || player == null || cleared)
            return ItemStack.EMPTY;
        ItemStack current = player.getInventory().getItem(boundSlot);
        if (current.isEmpty() || current.getItem() != expectedItem)
            return ItemStack.EMPTY;

        return player.level().isClientSide() || current == itemStack1 ? current : ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return player == this.player && !getLiveStack().isEmpty();
    }

    @Override
    public boolean isThisContainer(ItemStack stack) {
        return !stack.isEmpty() && stack == getLiveStack();
    }

    public boolean changeDirection(int direction) {
        if (player.level().isClientSide() || direction < 0 || direction > 6)
            return false;
        ItemStack live = getLiveStack();
        if (live.isEmpty())
            return false;
        live.set(DataComponentsInit.DIRECTION,(byte) direction);
        syncStack();
        return true;
    }

    private void syncStack() {
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();

        if (boundSlot == 40 && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(-2, 0, boundSlot, getLiveStack().copy()));
        }
    }

    public static FluidStack readFluidFilter(ItemStack filter) {
        if (filter == null || filter.isEmpty())
            return FluidStack.EMPTY;
        IFluidHandlerItem handler = FluidHandlerFix.getFluidHandler(filter.copyWithCount(1));
        if (handler == null)
            return FluidStack.EMPTY;
        FluidStack fluid = handler.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.SIMULATE);
        if (fluid.isEmpty())
            return FluidStack.EMPTY;
        FluidStack copy = fluid.copy();
        copy.setAmount(1);
        return copy;
    }

    @Override
    public ContainerMenuBase<ItemStackUpgradeModules> getGuiContainer(Player player) {
        return new ContainerMenuUpgrade(this, player);
    }

    @Override
    public int getContainerSize() {
        return FILTER_COUNT;
    }

    @Override
    public boolean isEmpty() {
        return list.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < FILTER_COUNT ? list.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (amount <= 0)
            return ItemStack.EMPTY;
        ItemStack result = getItem(slot).copy();
        setItem(slot, ItemStack.EMPTY);
        return result;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= FILTER_COUNT)
            return;
        if (!player.level().isClientSide() && getLiveStack().isEmpty())
            return;
        ItemStack filter = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        list.set(slot, filter);
        if (fluid)
            fluidStackList.set(slot, readFluidFilter(filter));
        save();
    }

    public ContainerAdditionalItem getContainerAdditionItem() {
        return containerAdditionItem;
    }

    @Override
    protected void save() {
        if (player == null || player.level().isClientSide() || cleared)
            return;
        ItemStack live = getLiveStack();
        if (live.isEmpty())
            return;
        ContainerAdditionalItem current = live.getOrDefault(DataComponentsInit.CONTAINER_ADDITIONAL, ContainerAdditionalItem
                .EMPTY);

        if (current.listItem().isEmpty() && isEmpty())
            return;
        if (current.equals(new ContainerAdditionalItem(list)))
            return;
        containerAdditionItem = current.updateItems(live, list);
        syncStack();
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public ScreenIndustrialUpgrade<ContainerMenuBase<? extends CustomWorldContainer>> getGui(Player player,
            ContainerMenuBase<? extends CustomWorldContainer> menu) {
        return new ScreenUpgrade((ContainerMenuUpgrade) menu, itemStack1);
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return true;
    }
}
