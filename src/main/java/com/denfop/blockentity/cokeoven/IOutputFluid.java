package com.denfop.blockentity.cokeoven;

import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.api.multiblock.IMultiElement;
import com.denfop.componets.Fluids;

public interface IOutputFluid extends IMultiElement {

    MachineFluidTank getFluidTank();

    Fluids getFluid();

}
