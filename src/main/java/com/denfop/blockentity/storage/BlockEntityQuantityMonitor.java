package com.denfop.blockentity.storage;

import com.denfop.blocks.mechanism.BlockStorageSystemEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public final class BlockEntityQuantityMonitor extends BlockEntityDisplayMonitor {
    public BlockEntityQuantityMonitor(BlockPos pos, BlockState state) {
        super(BlockStorageSystemEntity.quantity_monitor, pos, state);
    }

    @Override
    public BlockStorageSystemEntity getTeBlock() {
        return BlockStorageSystemEntity.quantity_monitor;
    }

    @Override
    public boolean crafting() {
        return false;
    }
}
