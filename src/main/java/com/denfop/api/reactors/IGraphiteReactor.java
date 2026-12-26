package com.denfop.api.reactors;

import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.api.multiblock.IMainMultiBlock;
import com.denfop.componets.Energy;
import net.minecraft.world.item.ItemStack;

public interface IGraphiteReactor extends IAdvReactor, IMainMultiBlock {

    MachineFluidTank getWaterTank();

    MachineFluidTank getCoalDioxideTank();

    ItemStack getGraphite(int index);

    boolean canWorkWithGraphite();

    int getLevelGraphite(int index);

    double getFuelGraphite(int index);

    void consumeFuelGraphite(int index, double fuel);

    void consumeGraphite(int index);

    MachineFluidTank getSteamTank();

    MachineFluidTank getOxideTank();


    double workCoolant(double heat);

    void updateDataReactor();

    Energy getEnergy();

}
