package com.denfop.componets.energy;

import com.denfop.api.energy.interfaces.EnergyAcceptor;
import com.denfop.api.energy.interfaces.EnergyEmitter;
import com.denfop.api.energy.interfaces.EnergyTile;
import com.denfop.api.energy.interfaces.MultiDual;
import com.denfop.api.otherenergies.common.InfoTile;
import com.denfop.componets.Energy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class EnergyNetDelegateMultiDual extends EnergyNetDelegate implements MultiDual {
    int hashCodeSource;

    List<Integer> energyTicks = new ArrayList<>();

    public EnergyNetDelegateMultiDual(Energy block) {
        super(block);
    }
    public EnergyNetDelegateMultiDual(Energy block, BlockPos pos) {
        super(block, pos);
    }
    public boolean acceptsEnergyFrom(EnergyEmitter emitter, Direction dir) {
        for (Direction facing1 : this.sinkDirections) {
            if (facing1.ordinal() == dir.ordinal()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int getHashCodeSource() {
        return hashCodeSource;
    }

    @Override
    public void setHashCodeSource(final int hashCode) {
        hashCodeSource = hashCode;
    }

    public List<InfoTile<EnergyTile>> getValidReceivers() {
        return validReceivers;
    }

    @Override
    public void AddTile(final EnergyTile tile, final Direction dir) {
        super.AddTile(tile, dir);
    }

    @Override
    public void RemoveTile(final EnergyTile tile, final Direction dir) {
        super.RemoveTile(tile, dir);
    }

    @Override
    public Map<Direction, EnergyTile> getTiles() {
        return this.energyConductorMap;
    }

    public boolean emitsEnergyTo(EnergyAcceptor receiver, Direction dir) {
        for (Direction facing1 : this.sourceDirections) {
            if (facing1.ordinal() == dir.ordinal()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public @NotNull
    BlockPos getPos() {
        return this.worldPosition;
    }

    public double getDemandedEnergy() {
        return !this.receivingDisabled && this.buffer.storage < buffer.capacity
                ? buffer.capacity - this.buffer.storage
                : 0.0D;
    }

    public double canExtractEnergy() {
        return !this.sendingSidabled
                ? this.getSourceEnergy()
                : 0.0D;
    }

    public int getSinkTier() {
        return buffer.sinkTier;
    }

    public int getSourceTier() {
        return buffer.sourceTier;
    }

    public void receiveEnergy(double amount) {
        this.buffer.storage = this.buffer.storage + amount;
    }

    public void extractEnergy(double amount) {
        assert amount <= this.buffer.storage;

        this.buffer.storage = this.buffer.storage - amount;
    }

    @Override
    public List<Integer> getEnergyTickList() {
        return energyTicks;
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
    public boolean isSource() {
        return !this.sendingSidabled;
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
        return !this.receivingDisabled;
    }

    @Override
    public double getPerEnergy1() {
        return this.perenergy1;
    }

    @Override
    public double getPastEnergy1() {
        return this.pastEnergy1;
    }

    @Override
    public void setPastEnergy1(final double pastEnergy) {
        this.pastEnergy1 = pastEnergy;
    }

    @Override
    public void addPerEnergy1(final double setEnergy) {
        this.perenergy1 += setEnergy;
    }
}
