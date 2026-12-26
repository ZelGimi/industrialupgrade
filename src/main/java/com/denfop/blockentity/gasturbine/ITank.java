package com.denfop.blockentity.gasturbine;

import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.api.multiblock.IMultiElement;

public interface ITank extends IMultiElement {

    MachineFluidTank getTank();

}
