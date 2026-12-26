package com.denfop.blockentity.cyclotron;

import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.api.multiblock.IMultiElement;

public interface ICryogen extends IMultiElement {

    MachineFluidTank getCryogenTank();

}
