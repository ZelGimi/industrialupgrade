package com.denfop.api.energy.forgeenergy;

import com.denfop.api.energy.interfaces.EnergyAcceptor;
import com.denfop.api.energy.interfaces.EnergySource;
import com.denfop.api.energy.networking.EnergyNetGlobal;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;


public class EnergyForgeSource extends EnergyForge implements EnergySource {
    private double perenergy;
    private double pastEnergy;
    private double tick;

    public EnergyForgeSource(BlockEntity blockEntity) {
        super(blockEntity);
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
