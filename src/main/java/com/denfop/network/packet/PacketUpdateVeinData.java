package com.denfop.network.packet;

import com.denfop.IUCore;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public class PacketUpdateVeinData implements IPacket {
    private CustomPacketBuffer buffer;

    public PacketUpdateVeinData() {
    }

    public PacketUpdateVeinData(ServerPlayer player) {
        CustomPacketBuffer buffer = new CustomPacketBuffer(player.registryAccess());
        buffer.writeByte(this.getId());
        buffer.writeString(player.getName().getString());
        buffer.writeLong(com.denfop.datagen.loader.VeinDataLoader.worldSeed());
        buffer.writeString(com.denfop.datagen.loader.VeinDataLoader.networkSnapshot());
        this.buffer = buffer;
        IUCore.network.getServer().sendPacket(this, buffer, player);
    }

    public CustomPacketBuffer getPacketBuffer() {
        return buffer;
    }

    @Override
    public void setPacketBuffer(CustomPacketBuffer customPacketBuffer) {
        buffer = customPacketBuffer;
    }

    @Override
    public byte getId() {
        return 75;
    }

    @Override
    public void readPacket(final CustomPacketBuffer customPacketBuffer, final Player entityPlayer) {
        String recipient = customPacketBuffer.readString();
        if (entityPlayer != null && !entityPlayer.getName().getString().equals(recipient)) {
            return;
        }
        IUCore.seed_level = customPacketBuffer.readLong();
        com.denfop.datagen.loader.VeinDataLoader.acceptNetworkSnapshot(customPacketBuffer.readString());
    }

    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.SERVER;
    }
}
