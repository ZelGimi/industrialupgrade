package com.denfop.network.packet;

import com.denfop.IUCore;
import com.denfop.client.machinehud.MachineHud;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import java.io.IOException;

public final class PacketMachineHudSnapshot implements IPacket {
    public PacketMachineHudSnapshot() {}

    public PacketMachineHudSnapshot(CompoundTag tag, ServerPlayer player) {
        CustomPacketBuffer buffer = new CustomPacketBuffer();
        buffer.writeByte(getId());
        try {
            EncoderHandler.encode(buffer, tag, false);
        } catch (IOException ex) {
            return;
        }
        buffer.flip();
        IUCore.network.getServer().sendPacket(buffer, player);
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
            CompoundTag tag = DecoderHandler.decode(buffer, CompoundTag.class);
            MachineHud.accept(tag);
        } catch (IOException ignored) {}
    }
}
