package com.denfop.network.packet;

import com.denfop.IUCore;
import com.denfop.api.machinehud.MachineHudData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class PacketMachineHudRequest implements IPacket {
    public PacketMachineHudRequest() {}
    public PacketMachineHudRequest(Player player, BlockPos pos, int serial, boolean open) {
        CustomPacketBuffer buffer = new CustomPacketBuffer();
        buffer.writeByte(getId());
        buffer.writeLong(pos.asLong());
        buffer.writeInt(serial);
        buffer.writeBoolean(open);
        buffer.flip();
        IUCore.network.getClient().sendPacket(buffer);
    }

    @Override
    public byte getId() {
        return (byte) 210;
    }
    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.CLIENT;
    }
    @Override
    public void readPacket(CustomPacketBuffer data, Player player) {
        if (!(player instanceof ServerPlayer server) || data.readableBytes() != 13)
            return;
        BlockPos pos = BlockPos.of(data.readLong());
        int serial = data.readInt();
        boolean open = data.readBoolean();
        MachineHudData.request(server, pos, serial, open);
    }
}
