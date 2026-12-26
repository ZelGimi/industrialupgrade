package com.denfop.render.oilquarry;


import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.world.level.block.state.BlockState;

public class DataBlock {

    BlockStateModel state;
    private BlockState blockState;

    public DataBlock(BlockState blockState) {
        this.blockState = blockState;
    }

    public BlockStateModel getState() {
        return state;
    }

    public void setState(final BlockStateModel state) {
        this.state = state;
    }

    public BlockState getBlockState() {
        return blockState;
    }

    public void setBlockState(final BlockState blockState) {
        this.blockState = blockState;
    }

}
