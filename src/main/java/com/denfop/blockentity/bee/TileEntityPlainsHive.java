package com.denfop.blockentity.bee;

import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.mechanism.BlockHiveEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class TileEntityPlainsHive extends TileEntityHive {
    public TileEntityPlainsHive(BlockPos pos, BlockState state) {
        super(4, BlockHiveEntity.plains_hive, pos, state);
    }

    @Override
    public BlockTileEntity getBlock() {
        return IUItem.hive.getBlock(getTeBlock().getId());
    }

    @Override
    public MultiBlockEntity getTeBlock() {
        return BlockHiveEntity.plains_hive;
    }
}
