package com.denfop.items;

import com.denfop.config.ModConfig;
import com.denfop.IUCore;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.tabs.IItemTab;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class ItemSmallFluidCell extends ItemFluidContainer implements IItemTab {
    public ItemSmallFluidCell() {
        super(ModConfig.itemInt("small_fluid_cell_capacity", 500));
    }

    public boolean canfill(Fluid fluid) {
        return true;
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.fluidCellTab;
    }

    @Override
    public void fillItemCategory(CreativeModeTab p_41391_, NonNullList<ItemStack> p_41392_) {
        if (this.allowedIn(p_41391_)) {
            p_41392_.addAll(getAllStacks());
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Item.TooltipContext level,
            List<Component> list, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, level, list, tooltipFlag);
    }

    public IFluidHandlerItem initCapabilities(ItemStack stack) {
        return new CapabilityFluidHandlerItem(() -> DataComponentsInit.FLUID.get(), stack, 500) {
            public boolean canFillFluidType(FluidStack fluid) {
                return !fluid.isEmpty() && ItemSmallFluidCell.this.canfill(fluid.getFluid());
            }

            public boolean canDrainFluidType(FluidStack fluid) {
                return !fluid.isEmpty() && ItemSmallFluidCell.this.canfill(fluid.getFluid());
            }

            @Override
            public int fill(FluidStack resource, FluidAction doFill) {
                if (resource.isEmpty()) {
                    return 0;
                }
                return super.fill(resource, doFill);
            }

            @Override
            public @NotNull
            FluidStack drain(int maxDrain, FluidAction doDrain) {
                return super.drain(maxDrain, doDrain);
            }

            @Override
            public @NotNull
            FluidStack drain(FluidStack resource, FluidAction doDrain) {
                if (resource.isEmpty()) {
                    return FluidStack.EMPTY;
                }
                return super.drain(resource, doDrain);
            }

            @NotNull
            @Override
            public ItemStack getContainer() {
                return getFluid() == FluidStack.EMPTY ? new ItemStack(container.getItem()) : container;
            }
        };
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        return InteractionResultHolder.fail(player.getItemInHand(hand));
    }
}
