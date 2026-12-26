package com.denfop.items;


import net.minecraft.resources.ResourceKey;
import com.denfop.config.ModConfig;
import com.denfop.IUCore;
import com.denfop.tabs.IItemTab;
import net.minecraft.core.NonNullList;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;


public class ItemSmallFluidCell extends ItemFluidContainer implements IItemTab {
    public ItemSmallFluidCell(ResourceKey<Item> key) {
        super(key, ModConfig.itemInt("small_fluid_cell_capacity", 500));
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
    protected int transferCapacity() {
        return 500;
    }


    @Override
    public InteractionResult use(Level world, Player player, InteractionHand hand) {


        return InteractionResult.FAIL;
    }


}
