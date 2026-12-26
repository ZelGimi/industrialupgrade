package com.denfop.blockentity.reactors.gas.socket;

import com.denfop.config.ModConfig;
import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.blockentity.reactors.gas.ISocket;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.mechanism.BlockGasReactorEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

public class BlockEntityPerSocket extends BlockEntityMainSocket implements ISocket {
    public BlockEntityPerSocket(BlockPos pos, BlockState state) {
        super(Math.max(3000000, ModConfig.mechanismInt("perfect_gas_cooling_reactor_socket_capacity", 3000000)),
                BlockGasReactorEntity.per_gas_socket, pos, state);
    }

    @Override
    public MultiBlockEntity getTeBlock() {
        return BlockGasReactorEntity.per_gas_socket;
    }

    @Override
    public BlockTileEntity getBlock() {
        return IUItem.gas_reactor.getBlock(getTeBlock());
    }

    @Override
    public int getBlockLevel() {
        return 3;
    }
}
