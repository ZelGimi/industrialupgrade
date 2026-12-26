package com.denfop.network.packet;

import com.denfop.IUCore;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class PacketMachineHudSnapshot implements IPacket {
    private CustomPacketBuffer buffer;

    public PacketMachineHudSnapshot() {}

    public PacketMachineHudSnapshot(CompoundTag tag, ServerPlayer player) {
        CustomPacketBuffer buffer = new CustomPacketBuffer(player.registryAccess());
        buffer.writeByte(getId());
        buffer.writeNbt(tag);
        buffer.flip();
        this.buffer = buffer;
        IUCore.network.getServer().sendPacket(this, buffer, player);
    }

    @Override
    public CustomPacketBuffer getPacketBuffer() {
        return buffer;
    }

    @Override
    public void setPacketBuffer(CustomPacketBuffer buffer) {
        this.buffer = buffer;
    }

    @Override
    public byte getId() {
        return (byte) 211;
    }

    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.SERVER;
    }

    @Override
    public void readPacket(CustomPacketBuffer buffer, Player player) {
        CompoundTag snapshot = buffer.readNbt();
        if (player.level().isClientSide() && snapshot != null)
            IUCore.proxy.acceptMachineHud(snapshot);
    }
}
