package com.denfop.network.packet;

import com.denfop.IUCore;
import com.denfop.api.otherenergies.common.EnergyBase;
import com.denfop.api.otherenergies.common.interfaces.Sink;
import com.denfop.api.otherenergies.common.interfaces.Source;
import com.denfop.api.otherenergies.common.networking.Path;
import com.denfop.api.storage.ElectricStorage;
import com.denfop.blockentity.storage.BlockEntityController;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class PacketClientUpdateNetworkSystem implements IPacket {
    public PacketClientUpdateNetworkSystem() {
    }

    public PacketClientUpdateNetworkSystem(Level level, BlockPos pos) {
        CustomPacketBuffer customPacketBuffer = new CustomPacketBuffer();
        customPacketBuffer.writeByte(getId());

        try {
            EncoderHandler.encode(customPacketBuffer, level);
            EncoderHandler.encode(customPacketBuffer, pos);
        } catch (IOException ignored) {
        }
        IUCore.network.getClient().sendPacket(customPacketBuffer);
    }

    @Override
    public byte getId() {
        return 127;
    }

    @Override
    public void readPacket(final CustomPacketBuffer customPacketBuffer, final Player entityPlayer) {
        try {
            Level level = (Level) DecoderHandler.decode(customPacketBuffer);
            BlockPos pos = (BlockPos) DecoderHandler.decode(customPacketBuffer);

            if (level.getBlockEntity(pos) instanceof BlockEntityController controller) {
                List<Path> paths = EnergyBase.storage.getLocalSystem(controller.getWorld()).getPaths((Source) controller
                        .energy.delegate);
                List<BlockPos> posList = new ArrayList<>();
                if (paths != null)
                    paths.forEach(path -> {
                        Sink sink = path.getTarget();
                        BlockEntity blockEntity = controller.getWorld().getBlockEntity(sink.getPos());
                        if (blockEntity instanceof ElectricStorage storage) {
                            posList.add(sink.getPos());
                        }
                    });
                if (!posList.isEmpty()) {
                    new PacketCreateNetwork(pos, level, posList);
                    new PacketUpdateNetworkSystem(level, posList, pos, false);
                }
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.CLIENT;
    }
}
