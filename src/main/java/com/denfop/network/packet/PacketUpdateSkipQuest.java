package com.denfop.network.packet;

import com.denfop.IUCore;
import com.denfop.api.guidebook.GuideBookCore;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

public class PacketUpdateSkipQuest implements IPacket {
    private CustomPacketBuffer buffer;

    public PacketUpdateSkipQuest() {
    }

    public PacketUpdateSkipQuest(Player player, String tab, String quest) {
        CustomPacketBuffer customPacketBuffer = new CustomPacketBuffer(player.registryAccess());
        customPacketBuffer.writeByte(getId());
        customPacketBuffer.writeUUID(player.getUUID());
        customPacketBuffer.writeString(tab);
        customPacketBuffer.writeString(quest);
        this.buffer = customPacketBuffer;
        IUCore.network.getClient().sendPacket(this, customPacketBuffer);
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
        return 72;
    }

    @Override
    public void readPacket(final CustomPacketBuffer customPacketBuffer, final Player entityPlayer) {
        final UUID uuid = customPacketBuffer.readUUID();
        String tab = customPacketBuffer.readString();
        String quest = customPacketBuffer.readString();
        if (!(entityPlayer instanceof net.minecraft.server.level.ServerPlayer player) || !player.getUUID().equals(uuid))
            return;
        if (player.getServer() == null)
            return;
        Runnable action = () -> com.denfop.api.guidebook.QuestProgress.skip(player, tab, quest);
        if (player.getServer().isSameThread())
            action.run();
        else
            player.getServer().execute(action);
    }

    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.CLIENT;
    }
}
