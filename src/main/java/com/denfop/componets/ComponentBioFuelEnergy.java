package com.denfop.componets;

import com.denfop.api.otherenergies.common.EnergyType;
import com.denfop.blockentity.base.BlockEntityInventory;
import com.denfop.blocks.FluidName;
import com.denfop.effects.EffectsRegister;
import com.denfop.utils.ModUtils;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import java.util.Collections;
import java.util.List;
import java.util.Set;

public class ComponentBioFuelEnergy extends ComponentBaseEnergy {
    public static int speedGeneration = 1;
    Fluids.InternalFluidTank fluidTank;

    public ComponentBioFuelEnergy(EnergyType type, BlockEntityInventory parent, double capacity) {
        this(type, parent, capacity, Collections.emptySet(), Collections.emptySet(), 1);
    }

    public ComponentBioFuelEnergy(
            EnergyType type, BlockEntityInventory parent,
            double capacity,
            Set<Direction> sinkDirections,
            Set<Direction> sourceDirections,
            int tier
    ) {
        this(type, parent, capacity, sinkDirections, sourceDirections, tier, tier, false);
    }

    public ComponentBioFuelEnergy(
            EnergyType type, BlockEntityInventory parent,
            double capacity,
            Set<Direction> sinkDirections,
            Set<Direction> sourceDirections,
            int sinkTier,
            int sourceTier,
            boolean fullEnergy
    ) {
        super(type, parent, capacity, sinkDirections, sourceDirections, sinkTier, sourceTier);
    }

    public ComponentBioFuelEnergy(
            EnergyType type, BlockEntityInventory parent,
            double capacity,
            List<Direction> sinkDirections,
            List<Direction> sourceDirections,
            int sinkTier,
            int sourceTier,
            boolean fullEnergy
    ) {
        super(type, parent, capacity, sinkDirections, sourceDirections, sinkTier, sourceTier);
    }

    public static ComponentBioFuelEnergy asBasicSink(BlockEntityInventory parent, double capacity) {
        return asBasicSink(parent, capacity, 1);
    }

    public static ComponentBioFuelEnergy asBasicSink(BlockEntityInventory parent, double capacity, int tier) {
        return new ComponentBioFuelEnergy(EnergyType.BIOFUEL, parent, capacity, ModUtils.allFacings, Collections.emptySet(),
                tier);
    }

    public static ComponentBioFuelEnergy asBasicSource(BlockEntityInventory parent, double capacity) {
        return asBasicSource(parent, capacity, 1);
    }

    public static ComponentBioFuelEnergy asBasicSource(BlockEntityInventory parent, double capacity, int tier) {
        return new ComponentBioFuelEnergy(EnergyType.BIOFUEL, parent, capacity, Collections.emptySet(), ModUtils.allFacings,
                tier);
    }

    public FluidTank getFluidTank() {
        return fluidTank;
    }

    public void setFluidTank(final FluidTank fluidTank) {
        this.fluidTank = (Fluids.InternalFluidTank) fluidTank;
        fluidTank.setCapacity((int) this.buffer.capacity);
    }

    @Override
    public void onPlaced(ItemStack stack, LivingEntity placer, Direction facing) {
        super.onPlaced(stack, placer, facing);
    }
    @Override
    public void updateEntityServer() {
        super.updateEntityServer();
        if (this.buffer.storage != fluidTank.getFluid().getAmount()) {
            if (fluidTank.modeFluid == 1) {
                fluidTank.modeFluid = 0;
                this.buffer.storage = fluidTank.getFluid().getAmount();
            } else {
                fluidTank.drain(fluidTank.getFluidAmount(), IFluidHandler.FluidAction.EXECUTE);
                if (this.buffer.storage != 0)
                    fluidTank.fill(new FluidStack(FluidName.fluidbiomass.getInstance().get(),(int) this.buffer.storage),
                            IFluidHandler.FluidAction.EXECUTE);
            }
        }
        this.buffer.storage = fluidTank.getFluid().getAmount();
    }
    @Override
    public double addEnergy(final double amount) {
        this.buffer.storage = fluidTank.getFluidAmount();
        super.addEnergy(amount);
        if (fluidTank.getFluid().isEmpty() && amount >= 1) {
            fluidTank.fill(new FluidStack(FluidName.fluidbiomass.getInstance().get(),(int) this.buffer.storage),
                    IFluidHandler.FluidAction.EXECUTE);
        } else if (!fluidTank.getFluid().isEmpty()) {
            fluidTank.getFluid().setAmount((int) this.buffer.storage);
        }
        return amount;
    }

    @Override
    public boolean isServer() {
        return true;
    }

    @Override
    public boolean isClient() {
        return false;
    }

    @Override
    public boolean useEnergy(final double amount) {
        super.useEnergy(amount);
        if (!fluidTank.getFluid().isEmpty()) {
            fluidTank.getFluid().setAmount((int) this.buffer.storage);
            if (fluidTank.getFluid().getAmount() == 0) {
                fluidTank.setFluid(FluidStack.EMPTY);
            }
        }
        return true;
    }
}
