package com.denfop.api.energy.networking;

import com.denfop.api.energy.interfaces.EnergyConductor;
import com.denfop.api.otherenergies.common.EnergyType;
import com.denfop.api.otherenergies.common.IConductor;
import com.denfop.api.otherenergies.cool.ICoolConductor;
import com.denfop.api.otherenergies.heat.IHeatConductor;
import com.denfop.api.otherenergies.pressure.IPressureConductor;
import net.minecraft.core.BlockPos;

public class ConductorInfo {


    private final double breakdownEnergy;
    private final BlockPos pos;
    private byte tick;
    private double energy;
    private long lastServerTick = -1;

    public ConductorInfo(BlockPos pos, EnergyConductor energyConductor) {
        this.breakdownEnergy = energyConductor.getConductorBreakdownEnergy();
        this.pos = pos;
    }

    public ConductorInfo(BlockPos pos, IConductor energyConductor, EnergyType energyType) {
        this.breakdownEnergy = energyConductor.getConductorBreakdownEnergy(energyType);
        this.pos = pos;
    }
    public ConductorInfo(BlockPos pos, IPressureConductor energyConductor) {
        this.breakdownEnergy = 10;
        this.pos = pos;
    }
    public ConductorInfo(BlockPos pos, ICoolConductor energyConductor) {
        this.breakdownEnergy = energyConductor.getConductorBreakdownCold();
        this.pos = pos;
    }

    public ConductorInfo(BlockPos pos, IHeatConductor energyConductor) {
        this.breakdownEnergy = energyConductor.getConductorBreakdownHeat();
        this.pos = pos;
    }

    private static long serverTick() {
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        return server == null ? -1 : Integer.toUnsignedLong(server.getTickCount());
    }

    public void addEnergy(byte tick, double energy) {
        long now = serverTick();
        if (tick != this.tick || (now >= 0 && lastServerTick != now)) {
            this.tick = tick;
            this.energy = 0;
        }
        this.lastServerTick = now;
        this.energy += energy;
    }

    public double getEnergy(int tick) {
        long now = serverTick();
        if (now >= 0) {
            return lastServerTick >= 0 && (now == lastServerTick || now == lastServerTick + 1)
                    ? energy : 0;
        }
        int delta = (Byte.toUnsignedInt((byte) tick) - Byte.toUnsignedInt(this.tick)) & 255;
        return delta <= 1 ? energy : 0;
    }

    public BlockPos getPos() {
        return pos;
    }

    public double getBreakdownEnergy() {
        return breakdownEnergy;
    }

}
    
