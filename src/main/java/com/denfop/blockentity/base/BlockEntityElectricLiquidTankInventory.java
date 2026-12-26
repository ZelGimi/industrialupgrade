package com.denfop.blockentity.base;

import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.transfer.WorldFluidTransfer;
import com.denfop.componets.Fluids;
import com.google.common.base.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.transfer.fluid.FluidResource;


public abstract class BlockEntityElectricLiquidTankInventory extends BlockEntityElectricMachine {

    public Fluids fluids;
    public Fluids.InternalFluidTank fluidTank;

    public BlockEntityElectricLiquidTankInventory(
            final double MaxEnergy, final int tier, final int tanksize,
            Predicate<Fluid> fluids_list, MultiBlockEntity block, BlockPos pos, BlockState state
    ) {
        super(MaxEnergy, tier, 1, block, pos, state);

        this.fluids = this.addComponent(new Fluids(this));
        this.fluidTank = this.fluids.addTank("fluidTank", tanksize * 1000, fluids_list);

    }

    public BlockEntityElectricLiquidTankInventory(
            final double MaxEnergy, final int tier, final int tanksize, MultiBlockEntity block, BlockPos pos, BlockState state
    ) {
        super(MaxEnergy, tier, 1, block, pos, state);

        this.fluids = this.addComponent(new Fluids(this));
        this.fluidTank = this.fluids.addTank("fluidTank", tanksize * 1000);

    }


    public double getEnergy() {
        return this.energy.getEnergy();
    }

    public boolean useEnergy(double amount) {
        if (this.energy.canUseEnergy(amount)) {
            this.energy.useEnergy(amount);
            return true;
        }
        return false;
    }

    public MachineFluidTank getFluidTank() {
        return this.fluidTank;
    }


    protected final FluidStack pumpSource(BlockPos pos, boolean simulate) {
        if (!(this.getLevel() instanceof ServerLevel world) || !world.hasChunkAt(pos)) {
            return FluidStack.EMPTY;
        }

        BlockState state = world.getBlockState(pos);
        var fluid = state.getFluidState();
        if (!state.liquid() || !fluid.isSource()) {
            return FluidStack.EMPTY;
        }

        FluidResource resource = FluidResource.of(fluid.getType());
        boolean collected = WorldFluidTransfer.collectSource(this.fluidTank.getMenuTransferHandler(), resource,
                simulate, () -> world.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL));
        return collected ? resource.toStack(FluidType.BUCKET_VOLUME) : FluidStack.EMPTY;
    }

    public int gaugeLiquidScaled(int i) {
        return this.getFluidTank().getFluidAmount() <= 0
                ? 0
                : this.getFluidTank().getFluidAmount() * i / this.getFluidTank().getCapacity();
    }


}
