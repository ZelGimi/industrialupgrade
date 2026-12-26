package com.denfop.blockentity.mechanism.multimechanism;

import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.api.sound.EnumTypeAudio;
import com.denfop.componets.HeatComponent;

public interface IMultiMachine {

    MachineFluidTank getTank();

    int getSize(int size);

    void consume(int size);

    HeatComponent getHeat();

    boolean canoperate(int size);

    void initiate(int soundEvent);

    EnumTypeAudio getTypeAudio();
}
