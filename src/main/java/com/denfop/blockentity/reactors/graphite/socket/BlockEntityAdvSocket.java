package com.denfop.blockentity.reactors.graphite.socket;

import com.denfop.config.ModConfig;
import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.mechanism.BlocksGraphiteReactors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class BlockEntityAdvSocket extends BlockEntityMainSocket {
    public BlockEntityAdvSocket(BlockPos pos, BlockState state) {
        super(Math.max(200000, ModConfig.mechanismInt("improved_graphite_water_reactor_socket_capacity", 200000)),
                BlocksGraphiteReactors.graphite_adv_socket, pos, state);
    }

    @Override
    public MultiBlockEntity getTeBlock() {
        return BlocksGraphiteReactors.graphite_adv_socket;
    }

    @Override
    public BlockTileEntity getBlock() {
        return IUItem.graphite_reactor.getBlock(getTeBlock());
    }

    @Override
    public int getBlockLevel() {
        return 1;
    }
}
