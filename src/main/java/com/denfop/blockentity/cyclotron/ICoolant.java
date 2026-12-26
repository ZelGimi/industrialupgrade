package com.denfop.blockentity.cyclotron;

import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.api.multiblock.IMultiElement;

public interface ICoolant extends IMultiElement {

    MachineFluidTank getCoolantTank();

}
