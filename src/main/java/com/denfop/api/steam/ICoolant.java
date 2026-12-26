package com.denfop.api.steam;

import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.api.multiblock.IMultiElement;

public interface ICoolant extends IMultiElement {

    MachineFluidTank getCoolant();

    double getPower();

    int getPressure();
}
