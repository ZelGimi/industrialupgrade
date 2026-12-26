package com.denfop.network.packet;

import com.denfop.IUCore;
import com.denfop.network.NetworkManager;
import com.denfop.sound.MachineLoopSound;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import java.util.ArrayList;


public final class PacketMachineLoopSound implements IPacket {
    private CustomPacketBuffer buffer;
    public PacketMachineLoopSound() {}

    public static void send(ServerLevel world, BlockPos pos, SoundEvent sound) {
        if (IUCore.network == null || IUCore.network.getServer() == null
                || world.getServer() == null || !world.getServer().isRunning()) return;
        for (ServerPlayer player : NetworkManager.getPlayersInRange(world, pos, new ArrayList<ServerPlayer>())) {
            if (player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) > 24D * 24D) continue;
            PacketMachineLoopSound packet = new PacketMachineLoopSound();
            CustomPacketBuffer out = new CustomPacketBuffer(world.registryAccess());
            out.writeByte(packet.getId());
            out.writeBlockPos(pos);
            out.writeUtf(world.dimension().identifier().toString(), 256);
            out.writeUtf(sound.location().toString(), 256);
            packet.buffer = out;
            IUCore.network.getServer().sendPacket(packet, out, player);
        }
    }

    @Override public CustomPacketBuffer getPacketBuffer() { return buffer; }
    @Override public void setPacketBuffer(CustomPacketBuffer buffer) { this.buffer = buffer; }
    @Override public byte getId() { return 36; }
    @Override public EnumTypePacket getPacketType() { return EnumTypePacket.SERVER; }
    @Override public void readPacket(CustomPacketBuffer in, Player player) {
        BlockPos pos = in.readBlockPos();
        String dimension = in.readUtf(256);
        Identifier sound = Identifier.parse(in.readUtf(256));
        if (player != null && player.level().dimension().identifier().toString().equals(dimension)) {
            MachineLoopSound.refresh(pos, sound);
        }
    }
}
