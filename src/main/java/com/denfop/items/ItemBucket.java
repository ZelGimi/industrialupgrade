package com.denfop.items;

import com.denfop.IUCore;
import com.denfop.blocks.FluidName;
import com.denfop.tabs.IItemTab;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.BucketResourceHandler;

import java.util.Locale;

public class ItemBucket extends BucketItem implements IItemTab, ItemFluidCapabilities {

    public ItemBucket(Fluid fluid, FluidName fluidName, Properties properties) {
        super(fluid, properties.stacksTo(1).overrideDescription(descriptionId(fluidName)));
    }

    @Override
    public CreativeModeTab getItemCategory() {
        return IUCore.fluidCellTab;
    }

    private static String descriptionId(FluidName fluidName) {
        return "item.forge.bucketfilled." + fluidName.getName().toLowerCase(Locale.ROOT);
    }

    @Override
    public ResourceHandler<FluidResource> initTransferCapabilities(ItemAccess access) {
        return new BucketResourceHandler(access);
    }


}
