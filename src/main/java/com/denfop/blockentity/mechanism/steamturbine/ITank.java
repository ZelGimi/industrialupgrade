package com.denfop.blockentity.mechanism.steamturbine;

import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.api.multiblock.IMultiElement;

public interface ITank extends IMultiElement {

    MachineFluidTank getTank();

    void setWaterTank();

    void setSteamTank();

    void clear(boolean steam);

}
