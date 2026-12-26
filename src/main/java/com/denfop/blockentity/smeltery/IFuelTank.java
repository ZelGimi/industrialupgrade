package com.denfop.blockentity.smeltery;

import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.api.multiblock.IMultiElement;

public interface IFuelTank extends IMultiElement {

    MachineFluidTank getFuelTank();

    double getSpeed();

}
