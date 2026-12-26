package com.denfop.items;


import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

public interface ItemFluidCapabilities {

    ResourceHandler<FluidResource> initTransferCapabilities(ItemAccess access);
}
