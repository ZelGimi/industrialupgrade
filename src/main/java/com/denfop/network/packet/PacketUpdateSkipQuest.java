package com.denfop.network.packet;

import com.denfop.IUCore;
import com.denfop.api.guidebook.GuideBookCore;
import com.denfop.api.guidebook.QuestProgress;
import net.minecraft.server.level.ServerPlayer;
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
        customPacketBuffer.writeUtf(tab, 256);
        customPacketBuffer.writeUtf(quest, 256);
        this.buffer = customPacketBuffer;
        IUCore.network.getClient().sendPacket(this, customPacketBuffer);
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
        return 72;
    }

    @Override
    public void readPacket(final CustomPacketBuffer customPacketBuffer, final Player entityPlayer) {
        final UUID uuid = customPacketBuffer.readUUID();
        String tab = customPacketBuffer.readUtf(256);
        String quest = customPacketBuffer.readUtf(256);
        if (entityPlayer instanceof ServerPlayer player && player.getUUID().equals(uuid)
                && QuestProgress.trySkip(player, tab, quest)) {
            new PacketUpdateInformationAboutQuestsPlayer(GuideBookCore.uuidGuideMap.get(uuid), player);
        }
    }

    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.CLIENT;
    }

}
