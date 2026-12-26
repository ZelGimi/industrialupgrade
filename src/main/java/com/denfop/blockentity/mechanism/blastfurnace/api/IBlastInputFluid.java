package com.denfop.blockentity.mechanism.blastfurnace.api;

import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.componets.Fluids;

public interface IBlastInputFluid extends IBlastPart {

    MachineFluidTank getFluidTank();

    Fluids getFluid();

}
