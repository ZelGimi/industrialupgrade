package com.denfop.blockentity.storage;

import com.denfop.blocks.mechanism.BlockStorageSystemEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public final class BlockEntityCraftingStatusMonitor extends BlockEntityDisplayMonitor {
    public BlockEntityCraftingStatusMonitor(BlockPos pos, BlockState state) {
        super(BlockStorageSystemEntity.crafting_status_monitor, pos, state);
    }

    @Override
    public BlockStorageSystemEntity getTeBlock() {
        return BlockStorageSystemEntity.crafting_status_monitor;
    }

    @Override
    public boolean crafting() {
        return true;
    }
}
