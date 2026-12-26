package com.denfop.api.space.rovers.api;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import com.denfop.api.space.rovers.enums.EnumRoversLevel;
import com.denfop.api.space.rovers.enums.EnumTypeRovers;
import com.denfop.api.space.rovers.enums.EnumTypeUpgrade;

import java.util.List;

public interface IRoversItem {

    String getName();

    EnumTypeRovers getType();

    ResourceHandler<FluidResource> getFluidHandler(ItemAccess access);

    EnumRoversLevel getLevel();

    double getAddProgress();

    List<EnumTypeUpgrade> getUpgradeModules();
}
