package com.denfop.blockentity.smeltery;

import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.api.multiblock.IMainMultiBlock;

public interface IController extends IMainMultiBlock {

    MachineFluidTank getFirstTank();

}
