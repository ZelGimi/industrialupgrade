package com.denfop.network.packet;

import com.denfop.IUCore;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public class PacketSuccessUpdateColony implements IPacket {

    private CustomPacketBuffer buffer;

    public PacketSuccessUpdateColony() {
    }

    public PacketSuccessUpdateColony(Player entityPlayer) {
        CustomPacketBuffer customPacketBuffer = new CustomPacketBuffer(entityPlayer.registryAccess());
        customPacketBuffer.writeByte(getId());
        customPacketBuffer.writeUUID(entityPlayer.getUUID());
        customPacketBuffer.writeVarInt(entityPlayer.containerMenu.containerId);
        ItemStack.OPTIONAL_STREAM_CODEC.encode(customPacketBuffer, entityPlayer.containerMenu.getCarried());
        this.buffer = customPacketBuffer;
        IUCore.network.getServer().sendPacket(this, customPacketBuffer, (ServerPlayer) entityPlayer);
    }

    @Override
    public CustomPacketBuffer getPacketBuffer() {
        return buffer;
    }

    @Override
    public void setPacketBuffer(CustomPacketBuffer customPacketBuffer) {
        buffer = customPacketBuffer;
    }

    @Override
    public byte getId() {
        return 48;
    }

    @Override
    public void readPacket(final CustomPacketBuffer customPacketBuffer, final Player entityPlayer) {
        UUID owner = customPacketBuffer.readUUID();
        int menuId = customPacketBuffer.readVarInt();
        ItemStack carried = ItemStack.OPTIONAL_STREAM_CODEC.decode(customPacketBuffer);
        if (entityPlayer.getUUID().equals(owner) && entityPlayer.containerMenu.containerId == menuId) {
            entityPlayer.containerMenu.setCarried(carried);
        }
    }

    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.SERVER;
    }

}
