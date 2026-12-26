package com.denfop.componets;

import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.api.otherenergies.common.EnergyType;
import com.denfop.blockentity.base.BlockEntityInventory;
import com.denfop.blocks.FluidName;
import com.denfop.effects.EffectsRegister;
import com.denfop.utils.ModUtils;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.Collections;
import java.util.List;
import java.util.Set;

public class ComponentSteamEnergy extends ComponentBaseEnergy {

    public static int speedGeneration = 1;
    Fluids.InternalFluidTank fluidTank;
    private boolean boilerManaged;

    public void setBoilerManaged() {
        boilerManaged = true;
    }

    @Override
    public void onLoaded() {
        if (!boilerManaged && !loaded) {
            super.onLoaded();
        }
    }

    public void activateBoilerOutput() {
        if (!boilerManaged || loaded || !hasSteamOrEmpty()
                || parent.getLevel() == null || parent.getLevel().isClientSide()) {
            return;
        }

        buffer.storage = fluidTank.getFluidAmount();
        fluidTank.modeFluid = 0;
        super.onLoaded();
    }

    @Override
    public void onUnloaded() {
        if (boilerManaged && loaded) {
            syncBoilerTank();
            setSendingEnabled(false);
        }
        super.onUnloaded();
    }

    private boolean hasSteamOrEmpty() {
        return fluidTank != null && (fluidTank.getFluid().isEmpty()
                || fluidTank.getFluid().getFluid() == FluidName.fluidsteam.getInstance().get());
    }

    public boolean syncBoilerTank() {
        if (!boilerManaged || !loaded || !hasSteamOrEmpty()) {
            return false;
        }
        int amount = (int) Math.max(0.0, buffer.storage);
        if (fluidTank.getFluidAmount() != amount) {
            FluidStack current = fluidTank.getFluid();
            FluidStack synced = current.isEmpty()
                    ? new FluidStack(FluidName.fluidsteam.getInstance().get(), amount)
                    : current.copyWithAmount(amount);
            fluidTank.setFluid(amount == 0 ? FluidStack.EMPTY : synced);
            parent.setChanged();
        }
        fluidTank.modeFluid = 0;
        return true;
    }

    public boolean boilWater(Fluids.InternalFluidTank waterTank) {
        if (waterTank == null || waterTank == fluidTank || !syncBoilerTank() || buffer.capacity - buffer.storage < 8) {
            return false;
        }
        FluidResource water = FluidResource.of(waterTank.getFluid());
        if (water.isEmpty() || waterTank.getFluid().getFluid() != Fluids.WATER) {
            return false;
        }
        FluidResource steam = fluidTank.getFluid().isEmpty()
                ? FluidResource.of(FluidName.fluidsteam.getInstance().get())
                : FluidResource.of(fluidTank.getFluid());
        try (Transaction transaction = Transaction.openRoot()) {
            if (waterTank.getMenuTransferHandler().extract(0, water, 4, transaction) != 4
                    || fluidTank.getMenuTransferHandler().insert(0, steam, 8, transaction) != 8) {
                return false;
            }
            transaction.commit();
        }
        buffer.storage += 8;
        fluidTank.modeFluid = 0;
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
        return new ComponentSteamEnergy(EnergyType.STEAM, parent, capacity, ModUtils.allFacings, Collections.emptySet(), tier);
    }

    public static ComponentSteamEnergy asBasicSource(BlockEntityInventory parent, double capacity) {
        return asBasicSource(parent, capacity, 1);
    }

    public static ComponentSteamEnergy asBasicSource(BlockEntityInventory parent, double capacity, int tier) {
        return new ComponentSteamEnergy(EnergyType.STEAM, parent, capacity, Collections.emptySet(), ModUtils.allFacings, tier);
    }

    public MachineFluidTank getFluidTank() {
        return fluidTank;
    }

    public void setFluidTank(final MachineFluidTank fluidTank) {
        this.fluidTank = (Fluids.InternalFluidTank) fluidTank;
        fluidTank.setCapacity((int) this.buffer.capacity);
    }

    @Override
    public void onPlaced(ItemStack stack, LivingEntity placer, Direction facing) {
        super.onPlaced(stack, placer, facing);
    }
    @Override
    public void updateEntityServer() {
        if (!loaded || !hasSteamOrEmpty()) {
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
                fluidTank.extract(fluidTank.getFluidAmount());
                if (this.buffer.storage != 0)
                    fluidTank.insert(new FluidStack(FluidName.fluidsteam.getInstance().get(), (int) this.buffer.storage));
            }
        }
        this.buffer.storage = fluidTank.getFluid().getAmount();
        fluidTank.modeFluid = 0;
    }
    @Override
    public double addEnergy(final double amount) {
        if (boilerManaged) {
            return 0;
        }
        this.buffer.storage = fluidTank.getFluidAmount();
        super.addEnergy(amount);
        if (fluidTank.getFluid().isEmpty() && amount >= 1) {
            fluidTank.insert(new FluidStack(FluidName.fluidsteam.getInstance().get(), (int) this.buffer.storage));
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
        return true;
    }


    @Override
    public boolean useEnergy(final double amount) {
        if (boilerManaged) {
            if (!loaded || !hasSteamOrEmpty() || amount < 0 || !super.useEnergy(amount)) {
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
