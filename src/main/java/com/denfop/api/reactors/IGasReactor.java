package com.denfop.api.reactors;

import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.api.multiblock.IMainMultiBlock;
import com.denfop.componets.Energy;

public interface IGasReactor extends IAdvReactor, IMainMultiBlock {

    int getTemperatureRefrigerator();

    MachineFluidTank getHeliumTank();

    MachineFluidTank getWaterTank(int i);

    Energy getEnergy();

    MachineFluidTank getHydrogenTank(int i);

    MachineFluidTank getOxygenTank(int i);

    int getPressure(int i);

    int getLengthCompressors();

    int getEnergyCompressor(int i);

    void addHeliumToRegenerate(int col);

    int getCapacityHelium();

    int getHeliumToRegenerate();

    int getEnergyFan(int i);

    int getPowerFan(int i);

    void damageFan(int i);

    int getLengthFan();

    boolean hasFan();

    boolean hasPump();

    int getLengthPump();

    int getPowerPump(int i);

    int getEnergyPump(int i);

    void damagePump(int i);


}
