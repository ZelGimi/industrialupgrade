package com.denfop.blockentity.base;

import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.api.sound.EnumTypeAudio;
import com.denfop.componets.HeatComponent;

public interface IBioMachine {

    MachineFluidTank getTank();

    HeatComponent getHeat();

    void initiate(int soundEvent);

    EnumTypeAudio getTypeAudio();

}
