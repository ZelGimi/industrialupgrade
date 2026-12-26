package com.denfop.network.packet;

import com.denfop.IUCore;
import com.denfop.client.machinehud.MachineHud;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import java.io.IOException;

public final class PacketMachineHudSnapshot implements IPacket {
    private CustomPacketBuffer buffer;

    public PacketMachineHudSnapshot() {}

    public PacketMachineHudSnapshot(CompoundTag tag, ServerPlayer player) {
        CustomPacketBuffer buffer = new CustomPacketBuffer(player.registryAccess());
        buffer.writeByte(getId());
        try {
            EncoderHandler.encode(buffer, tag, false);
        } catch (IOException ex) {
            return;
        }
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
    @OnlyIn(Dist.CLIENT)
    public void readPacket(CustomPacketBuffer buffer, Player player) {
        try {
            MachineHud.accept(DecoderHandler.decode(buffer, CompoundTag.class));
        } catch (IOException ignored) {}
    }
}
