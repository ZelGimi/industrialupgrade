package com.denfop.items;


import com.denfop.config.ModConfig;
import com.denfop.IUCore;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.tabs.IItemTab;
import com.denfop.utils.KeyboardIU;
import com.denfop.utils.Localization;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;

import java.util.function.Consumer;

public class ItemReinforcedFluidCell extends ItemFluidContainer implements IItemTab {
    public ItemReinforcedFluidCell(ResourceKey<Item> key) {
        super(new Properties().setId(key).overrideDescription(com.denfop.utils.LegacyItemNames.description(key, "ItemMain")).stacksTo(1), ModConfig.itemInt("reinforced_fluid_cell_capacity", 10000));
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
    public Component getName(ItemStack pStack) {

        if (!pStack.has(DataComponentsInit.TYPE_RECIPE))
            return super.getName(pStack);
        else {
            FluidStack fluidStack = FluidUtil.getFirstStackContained(pStack);
            return fluidStack.getHoverName();
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        if (!stack.has(DataComponentsInit.TYPE_RECIPE)) {
            super.appendHoverText(stack, context, display, tooltip, flag);
            if (!KeyboardIU.isKeyDown(InputConstants.KEY_LSHIFT)) {
                tooltip.accept(Component.literal(Localization.translate("press.lshift")));
            }
            if (KeyboardIU.isKeyDown(InputConstants.KEY_LSHIFT)) {
                tooltip.accept(Component.literal(Localization.translate("iu.fluid_cell.info")));
            }
        }

    }

    @Override
    protected int transferCapacity() {
        return 10_000;
    }


    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {
        return useFluidCell(world, player, hand, true);
    }
}
