package com.denfop.blockentity.reactors.water.socket;

import com.denfop.config.ModConfig;
import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.mechanism.BlockWaterReactorsEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class BlockEntitySimpleSocket extends BlockEntityMainSocket {
    public BlockEntitySimpleSocket(BlockPos pos, BlockState state) {
        super(Math.max(50000, ModConfig.mechanismInt("liquid_reactor_socket_capacity", 50000)), BlockWaterReactorsEntity
                .water_socket, pos, state);
    }

    @Override
    public MultiBlockEntity getTeBlock() {
        return BlockWaterReactorsEntity.water_socket;
    }

    @Override
    public BlockTileEntity getBlock() {
        return IUItem.water_reactors_component.getBlock(getTeBlock());
    }

    @Override
    public int getBlockLevel() {
        return 0;
    }
}
