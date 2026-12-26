package com.denfop.api.reactors;

import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.api.multiblock.IMainMultiBlock;

public interface IFluidReactor extends IAdvReactor, IMainMultiBlock {

    MachineFluidTank getInputTank();

    MachineFluidTank getCoolantTank();

    MachineFluidTank getHotCoolantTank();

    MachineFluidTank getOutputTank();

    int getPressure();

    void addPressure(int pressure);

    void removePressure(int pressure);


}
