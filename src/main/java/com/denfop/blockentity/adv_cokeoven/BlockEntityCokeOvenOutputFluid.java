package com.denfop.blockentity.adv_cokeoven;

import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.blockentity.mechanism.multiblocks.base.BlockEntityMultiBlockElement;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.FluidName;
import com.denfop.blocks.mechanism.BlockAdvCokeOvenEntity;
import com.denfop.componets.Fluids;
import com.denfop.inventory.Inventory;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class BlockEntityCokeOvenOutputFluid extends BlockEntityMultiBlockElement implements IOutputFluid {


    private final Fluids fluids;
    MachineFluidTank tank;

    public BlockEntityCokeOvenOutputFluid(BlockPos pos, BlockState state) {
        super(BlockAdvCokeOvenEntity.adv_coke_oven_output_fluid, pos, state);
        this.fluids = this.addComponent(new Fluids(this));
        this.tank = fluids.addTank("tank", 10000, Inventory.TypeItemSlot.OUTPUT,
                Fluids.fluidPredicate(FluidName.fluidcreosote.getInstance().get())
        );

    }

    @Override
    public MachineFluidTank getFluidTank() {
        return tank;
    }


    @Override
    public Fluids getFluid() {
        return fluids;
    }

    public MultiBlockEntity getTeBlock() {
        return BlockAdvCokeOvenEntity.adv_coke_oven_output_fluid;
    }

    public BlockTileEntity getBlock() {
        return IUItem.adv_cokeoven.getBlock(getTeBlock());
    }


}
