package com.denfop.api.energy.forgeenergy;

import com.denfop.api.energy.interfaces.EnergyEmitter;
import com.denfop.api.energy.interfaces.EnergySink;
import com.denfop.api.energy.networking.EnergyNetGlobal;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.LinkedList;
import java.util.List;

public class EnergyForgeSink extends EnergyForge implements EnergySink {
    List<Integer> energyTicks = new LinkedList<>();
    private double perenergy;
    private double pastEnergy;
    private double tick;

    public EnergyForgeSink(BlockEntity blockEntity) {
        super(blockEntity);
    }

    @Override
    public boolean acceptsEnergyFrom(EnergyEmitter var1, Direction var2) {
        return getStorage(var2) != null;
    }

    @Override
    public double getPerEnergy() {
        return this.perenergy;
    }

    @Override
    public double getPastEnergy() {
        return this.pastEnergy;
    }

    @Override
    public void setPastEnergy(final double pastEnergy) {
        this.pastEnergy = pastEnergy;
    }

    @Override
    public void addPerEnergy(final double setEnergy) {
        this.perenergy += setEnergy;
    }

    @Override
    public void addTick(final double tick) {
        this.tick = tick;
    }

    @Override
    public double getTick() {
        return this.tick;
    }

    @Override
    public boolean isSink() {
        return true;
    }

    @Override
    public double getDemandedEnergy() {
        return 0;
    }

    @Override
    public double getDemandedEnergy(Direction direction) {
        return previewInsert(direction);
    }

    @Override
    public int getSinkTier(Direction direction) {
        return EnergyNetGlobal.instance.getTierFromPower(previewInsert(direction));
    }

    @Override
    public int getSinkTier() {
        return 1;
    }

    @Override
    public void receiveEnergy(Direction direction, double var2) {
        ForgeEnergyTransfer.exchange(getStorage(direction), var2, true, delivered -> {});
    }

    @Override
    public void receiveEnergy(double var2) {
    }

    @Override
    public List<Integer> getEnergyTickList() {
        return energyTicks;
    }
}
