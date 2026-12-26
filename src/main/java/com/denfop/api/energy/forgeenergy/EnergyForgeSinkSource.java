package com.denfop.api.energy.forgeenergy;

import com.denfop.api.energy.interfaces.Dual;
import com.denfop.api.energy.interfaces.EnergyAcceptor;
import com.denfop.api.energy.interfaces.EnergyEmitter;
import com.denfop.api.energy.networking.EnergyNetGlobal;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.LinkedList;
import java.util.List;

public class EnergyForgeSinkSource extends EnergyForge implements Dual {
    List<Integer> energyTicks = new LinkedList<>();
    private double perenergy;
    private double pastEnergy;
    private double tick;
    private double perenergy1;
    private double pastEnergy1;

    public EnergyForgeSinkSource(BlockEntity blockEntity) {
        super(blockEntity);
    }

    @Override
    public boolean acceptsEnergyFrom(EnergyEmitter var1, Direction var2) {
        return getStorage(var2.getOpposite()) != null;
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

    @Override
    public boolean isSource() {
        return true;
    }

    @Override
    public double canExtractEnergy(Direction direction) {
        return previewExtract(direction);
    }

    @Override
    public double canExtractEnergy() {
        return totalOffered();
    }

    @Override
    public int getSourceTier(Direction direction) {
        return EnergyNetGlobal.instance.getTierFromPower(previewExtract(direction));
    }

    @Override
    public void extractEnergy(Direction direction, double var1) {
        ForgeEnergyTransfer.exchange(getStorage(direction), var1, false, delivered -> {});
    }

    @Override
    public void extractEnergy(double var1) {
    }

    @Override
    public int getSourceTier() {
        return 1;
    }


    @Override
    public boolean emitsEnergyTo(EnergyAcceptor var1, Direction var2) {
        return getStorage(var2) != null;
    }
}
