package com.denfop.componets;

import com.denfop.api.otherenergies.common.EnergyType;
import com.denfop.blockentity.base.BlockEntityInventory;
import com.denfop.blocks.FluidName;
import com.denfop.effects.EffectsRegister;
import com.denfop.utils.ModUtils;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

import java.util.Collections;
import java.util.List;
import java.util.Set;

public class ComponentSteamEnergy extends ComponentBaseEnergy {
    public static int speedGeneration = 1;
    Fluids.InternalFluidTank fluidTank;

    private boolean boilerManaged;

    public void setBoilerManaged() {
        this.boilerManaged = true;
    }

    private boolean hasSteamOrEmpty() {
        return fluidTank != null && (fluidTank.getFluid().isEmpty()
                || fluidTank.getFluid().getFluid() == FluidName.fluidsteam.getInstance().get());
    }

    @Override
    public void onLoaded() {
        if (!boilerManaged && !this.loaded) {
            super.onLoaded();
        }
    }

    public void activateBoilerOutput() {
        if (!boilerManaged || this.loaded || !hasSteamOrEmpty()
                || this.parent.getLevel() == null || this.parent.getLevel().isClientSide) {
            return;
        }

        this.buffer.storage = fluidTank.getFluidAmount();
        fluidTank.modeFluid = 0;
        super.onLoaded();
    }

    @Override
    public void onUnloaded() {
        if (boilerManaged && this.loaded) {
            syncBoilerTank();

            this.setSendingEnabled(false);
        }
        super.onUnloaded();
    }

    public boolean syncBoilerTank() {
        if (!boilerManaged || !this.loaded || !hasSteamOrEmpty()) {
            return false;
        }
        int amount = (int) Math.max(0, this.buffer.storage);
        if (fluidTank.getFluidAmount() != amount) {
            if (amount == 0) {
                fluidTank.setFluid(FluidStack.EMPTY);
            } else {
                FluidStack remaining = fluidTank.getFluid().isEmpty()
                        ? new FluidStack(FluidName.fluidsteam.getInstance().get(), amount)
                        : fluidTank.getFluid().copy();
                remaining.setAmount(amount);
                fluidTank.setFluid(remaining);
            }
        }
        return true;
    }

    public boolean boilWater(Fluids.InternalFluidTank waterTank) {
        if (!boilerManaged || !this.loaded || waterTank == null || waterTank == fluidTank
                || !syncBoilerTank() || waterTank.getFluid().isEmpty()
                || waterTank.getFluid().getFluid() != net.minecraft.world.level.material.Fluids.WATER
                || waterTank.getFluidAmount() < 4 || this.buffer.capacity - this.buffer.storage < 8) {
            return false;
        }
        FluidStack steam = new FluidStack(FluidName.fluidsteam.getInstance().get(), 8);
        if (waterTank.drain(4, IFluidHandler.FluidAction.SIMULATE).getAmount() != 4
                || fluidTank.fill(steam, IFluidHandler.FluidAction.SIMULATE) != 8) {
            return false;
        }
        FluidStack oldWater = waterTank.getFluid().copy();
        FluidStack oldSteam = fluidTank.getFluid().copy();

        if (fluidTank.fill(steam, IFluidHandler.FluidAction.EXECUTE) != 8
                || waterTank.drain(4, IFluidHandler.FluidAction.EXECUTE).getAmount() != 4) {
            fluidTank.setFluid(oldSteam);
            waterTank.setFluid(oldWater);
            return false;
        }
        this.buffer.storage += 8;
        return true;
    }

    public ComponentSteamEnergy(EnergyType type, BlockEntityInventory parent, double capacity) {
        this(type, parent, capacity, Collections.emptySet(), Collections.emptySet(), 1);
    }

    public ComponentSteamEnergy(
            EnergyType type, BlockEntityInventory parent,
            double capacity,
            Set<Direction> sinkDirections,
            Set<Direction> sourceDirections,
            int tier
    ) {
        this(type, parent, capacity, sinkDirections, sourceDirections, tier, tier, false);
    }

    public ComponentSteamEnergy(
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

    public ComponentSteamEnergy(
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

    public static ComponentSteamEnergy asBasicSink(BlockEntityInventory parent, double capacity) {
        return asBasicSink(parent, capacity, 1);
    }

    public static ComponentSteamEnergy asBasicSink(BlockEntityInventory parent, double capacity, int tier) {
        return new ComponentSteamEnergy(EnergyType.STEAM, parent, capacity, ModUtils.allFacings, Collections.emptySet(),
                tier);
    }

    public static ComponentSteamEnergy asBasicSource(BlockEntityInventory parent, double capacity) {
        return asBasicSource(parent, capacity, 1);
    }

    public static ComponentSteamEnergy asBasicSource(BlockEntityInventory parent, double capacity, int tier) {
        return new ComponentSteamEnergy(EnergyType.STEAM, parent, capacity, Collections.emptySet(), ModUtils.allFacings,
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
    public boolean writeInBuffer() {
        return true;
    }

    @Override
    public void onPlaced(ItemStack stack, LivingEntity placer, Direction facing) {
        super.onPlaced(stack, placer, facing);
    }

    @Override
    public double addEnergy(final double amount) {
        if (boilerManaged) {
            return 0;
        }
        this.buffer.storage = fluidTank.getFluidAmount();
        super.addEnergy(amount);
        if (fluidTank.getFluid().isEmpty() && amount >= 1) {
            fluidTank.fill(new FluidStack(FluidName.fluidsteam.getInstance().get(),(int) this.buffer.storage),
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
    public void updateEntityServer() {
        if (!this.loaded || !hasSteamOrEmpty()) {
            return;
        }
        if (boilerManaged) {
            syncBoilerTank();
            return;
        }
        super.updateEntityServer();
        if (this.buffer.storage != fluidTank.getFluid().getAmount()) {
            if (fluidTank.modeFluid == 1) {
                fluidTank.modeFluid = 0;
                this.buffer.storage = fluidTank.getFluid().getAmount();
            } else {
                fluidTank.drain(fluidTank.getFluidAmount(), IFluidHandler.FluidAction.EXECUTE);
                if (this.buffer.storage != 0)
                    fluidTank.fill(new FluidStack(FluidName.fluidsteam.getInstance().get(),(int) this.buffer.storage),
                            IFluidHandler.FluidAction.EXECUTE);
            }
        }
        this.buffer.storage = fluidTank.getFluid().getAmount();
        fluidTank.modeFluid = 0;
    }

    @Override
    public boolean isClient() {
        return true;
    }

    @Override
    public boolean useEnergy(final double amount) {
        if (boilerManaged) {
            if (!this.loaded || !hasSteamOrEmpty() || amount < 0 || !super.useEnergy(amount)) {
                return false;
            }
            syncBoilerTank();
            return true;
        }
        super.useEnergy(amount);
        if (!fluidTank.getFluid().isEmpty()) {
            fluidTank.getFluid().setAmount((int) this.buffer.storage);
            if (fluidTank.getFluid().getAmount() == 0) {
                fluidTank.setFluid(FluidStack.EMPTY);
            }
        }
        return true;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void updateEntityClient() {
        super.updateEntityClient();
        if (this.parent.getActive() && this.parent.getWorld().getGameTime() % 4 == 0) {
            double x = this.parent.getBlockPos().getX();
            double y = this.parent.getBlockPos().getY() + 1.0;
            double z = this.parent.getBlockPos().getZ();

            this.parent.getLevel().addParticle(
                    EffectsRegister.STEAM_ASH.get(),
                    x, y, z,
                    0.0, 0.1, 0.0
            );
        }
    }
}
