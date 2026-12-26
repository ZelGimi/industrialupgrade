package com.denfop.blocks.fluid;

import com.denfop.blocks.FluidName;
import net.neoforged.neoforge.fluids.FluidType;

public class IUFluidType extends FluidType {

    private final FluidName fluidName;

    public IUFluidType(FluidName fluidName, Properties properties) {
        super(properties);
        this.fluidName = fluidName;
    }

    @Override
    public int getLightLevel() {
        return fluidName == FluidName.fluidpahoehoe_lava ? 15 : super.getLightLevel();
    }

}
